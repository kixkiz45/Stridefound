import { useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { ApiError } from "../api/client";
import { createFoundReport, createLostReport } from "../api/reportApi";
import TextField from "../components/form/TextField";
import SelectField from "../components/form/SelectField";
import TextAreaField from "../components/form/TextAreaField";
import CheckboxField from "../components/form/CheckboxField";
import FormError from "../components/form/FormError";
import {
  CAMPUS_PLACES,
  CATEGORIES,
  COLORS,
  MAX_DESCRIPTION,
  MAX_PICKUP_INSTRUCTIONS,
  MAX_SHORT_TEXT,
} from "../constants/reportOptions";
import { todayLocal, validate } from "../features/report/reportValidation.mjs";
import "../styles/auth-forms.css";
import "./ReportPage.css";

/*
 * Report form for stories 2 and 3. /report?type=lost (default) reports a lost
 * item; ?type=found reports a found item and adds the pickup instructions /
 * share-email fields. On success it navigates to /my-reports with
 * state.justReported, which MyReportsPage reads to show a confirmation banner.
 * The form is keyed on the type so switching it in place resets all fields.
 */
export default function ReportPage() {
  const [searchParams] = useSearchParams();
  const isFound = searchParams.get("type") === "found";
  return <ReportForm key={isFound ? "found" : "lost"} isFound={isFound} />;
}

function ReportForm({ isFound }) {
  const navigate = useNavigate();

  const [itemName, setItemName] = useState("");
  const [category, setCategory] = useState("");
  const [color, setColor] = useState("");
  const [date, setDate] = useState("");
  const [campus, setCampus] = useState("");
  const [place, setPlace] = useState("");
  const [description, setDescription] = useState("");
  const [shareEmail, setShareEmail] = useState(true);
  const [pickupInstructions, setPickupInstructions] = useState("");
  const [fieldErrors, setFieldErrors] = useState({});
  const [formError, setFormError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  /*
   * The backend needs both campus and place (the sketch shows one dropdown).
   * Places depend on the campus, so changing it clears the chosen place.
   */
  function handleCampusChange(event) {
    setCampus(event.target.value);
    setPlace("");
  }

  async function handleSubmit(event) {
    event.preventDefault();

    const nextFieldErrors = validate(
      {
        itemName,
        category,
        color,
        date,
        campus,
        place,
        description,
        pickupInstructions,
        shareEmail,
      },
      isFound,
    );
    if (Object.keys(nextFieldErrors).length > 0) {
      setFieldErrors(nextFieldErrors);
      return;
    }

    setFieldErrors({});
    setFormError("");
    setSubmitting(true);
    try {
      const report = {
        itemName: itemName.trim(),
        category,
        color,
        description: description.trim(),
        date,
        campus,
        place,
      };
      if (isFound) {
        await createFoundReport({
          ...report,
          pickupInstructions: pickupInstructions.trim(),
          shareEmail,
        });
      } else {
        await createLostReport(report);
      }
      navigate("/my-reports", { state: { justReported: isFound ? "found" : true } });
    } catch (err) {
      // 401: session expired. Field errors show inline; anything else is form-level.
      if (err instanceof ApiError && err.status === 401) {
        navigate("/login", { state: { from: { pathname: "/report", search: isFound ? "?type=found" : "" } } });
      } else if (!(err instanceof ApiError)) {
        setFormError("Something went wrong. Please try again.");
      } else if (Object.keys(err.fieldErrors).length > 0) {
        setFieldErrors(err.fieldErrors);
      } else {
        setFormError(err.message);
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="report-card">
      <h2>{isFound ? "Report a found item" : "Report a lost item"}</h2>
      <FormError message={formError} />
      <form onSubmit={handleSubmit} noValidate>
        <TextField
          label="Item name *"
          name="itemName"
          value={itemName}
          onChange={(e) => setItemName(e.target.value)}
          error={fieldErrors.itemName}
          placeholder="e.g. Black wallet"
          maxLength={MAX_SHORT_TEXT}
        />

        <div className="report-form__row">
          <SelectField
            label="Category *"
            name="category"
            value={category}
            onChange={(e) => setCategory(e.target.value)}
            options={CATEGORIES}
            error={fieldErrors.category}
          />
          <SelectField
            label="Color *"
            name="color"
            value={color}
            onChange={(e) => setColor(e.target.value)}
            options={COLORS}
            error={fieldErrors.color}
          />
        </div>

        <div className="report-form__row">
          <TextField
            label={isFound ? "Date found *" : "Date lost *"}
            name="date"
            type="date"
            value={date}
            onChange={(e) => setDate(e.target.value)}
            error={fieldErrors.date}
            max={todayLocal()}
          />
          <SelectField
            label="Campus *"
            name="campus"
            value={campus}
            onChange={handleCampusChange}
            options={Object.keys(CAMPUS_PLACES)}
            error={fieldErrors.campus}
          />
        </div>

        <div className="report-form__row">
          <SelectField
            label="Campus location *"
            name="place"
            value={place}
            onChange={(e) => setPlace(e.target.value)}
            options={campus ? CAMPUS_PLACES[campus] : []}
            error={fieldErrors.place}
            disabled={!campus}
            placeholder={campus ? "Select..." : "Select a campus first"}
          />
        </div>

        <TextAreaField
          label="Description"
          name="description"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          error={fieldErrors.description}
          placeholder={
            isFound
              ? "Describe the item you found (brand, markings, contents...)"
              : "Describe the item (brand, markings, contents...)"
          }
          maxLength={MAX_DESCRIPTION}
        />

        {isFound && (
          <>
            <CheckboxField
              label="I agree to show my university email on this report."
              name="shareEmail"
              checked={shareEmail}
              onChange={(e) => setShareEmail(e.target.checked)}
              hint="Only on the details page, not on browse cards."
            />
            <TextField
              label="Pickup instructions (required if the box is unchecked)"
              name="pickupInstructions"
              value={pickupInstructions}
              onChange={(e) => setPickupInstructions(e.target.value)}
              error={fieldErrors.pickupInstructions || fieldErrors.contactMethodProvided}
              placeholder="Add pickup instructions here..."
              maxLength={MAX_PICKUP_INSTRUCTIONS}
            />
          </>
        )}

        <div className="report-form__actions">
          <button type="submit" className="btn-primary" disabled={submitting}>
            {submitting ? "Submitting..." : "Submit report"}
          </button>
          <button
            type="button"
            className="btn-secondary"
            onClick={() => navigate(-1)}
            disabled={submitting}
          >
            Cancel
          </button>
        </div>
      </form>
    </div>
  );
}
