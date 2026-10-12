import { useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { ApiError } from "../api/client";
import { createLostReport } from "../api/reportApi";
import TextField from "../components/form/TextField";
import SelectField from "../components/form/SelectField";
import TextAreaField from "../components/form/TextAreaField";
import FormError from "../components/form/FormError";
import {
  CAMPUS_PLACES,
  CATEGORIES,
  COLORS,
  MAX_DESCRIPTION,
  MAX_SHORT_TEXT,
} from "../constants/reportOptions";
import "../styles/auth-forms.css";
import "./ReportPage.css";

// Local date as yyyy-MM-dd. Not toISOString(), which uses UTC and can be a day off.
function todayLocal() {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return `${now.getFullYear()}-${month}-${day}`;
}

/*
 * Mirrors the rules in the backend's CreateLostReportRequest (required fields,
 * @PastOrPresent date, 255/1000 length limits). Keep the two in sync; the
 * backend is the authority and its fieldErrors are shown if they disagree.
 */
function validate({
  itemName,
  category,
  color,
  date,
  campus,
  place,
  description,
}) {
  const errors = {};
  if (!itemName.trim()) {
    errors.itemName = "Item name is required.";
  } else if (itemName.trim().length > MAX_SHORT_TEXT) {
    errors.itemName = `Item name must be at most ${MAX_SHORT_TEXT} characters.`;
  }
  if (!category) errors.category = "Category is required.";
  if (!color) errors.color = "Color is required.";
  if (!date) {
    errors.date = "Date lost is required.";
  } else if (date > todayLocal()) {
    errors.date = "Date lost must not be in the future.";
  }
  if (!campus) errors.campus = "Campus is required.";
  if (!place) errors.place = "Location is required.";
  if (!description.trim()) {
    errors.description = "Description is required.";
  } else if (description.trim().length > MAX_DESCRIPTION) {
    errors.description = `Description must be at most ${MAX_DESCRIPTION} characters.`;
  }
  return errors;
}

/*
 * Report form for story 2. /report?type=lost (default) shows the form;
 * ?type=found is a placeholder until story 3 adds a found-item endpoint.
 * On success it navigates to /my-reports with state.justReported, which
 * MyReportsPage reads to show a confirmation banner.
 */
export default function ReportPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const [itemName, setItemName] = useState("");
  const [category, setCategory] = useState("");
  const [color, setColor] = useState("");
  const [date, setDate] = useState("");
  const [campus, setCampus] = useState("");
  const [place, setPlace] = useState("");
  const [description, setDescription] = useState("");
  const [fieldErrors, setFieldErrors] = useState({});
  const [formError, setFormError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  // Must stay below all the hooks above (Rules of Hooks).
  if (searchParams.get("type") === "found") {
    return (
      <div className="report-card">
        <h2>Report a found item</h2>
        <p className="form-info">Reporting found items is coming soon.</p>
        <Link to="/report?type=lost">Report a lost item instead</Link>
      </div>
    );
  }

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

    const nextFieldErrors = validate({
      itemName,
      category,
      color,
      date,
      campus,
      place,
      description,
    });
    if (Object.keys(nextFieldErrors).length > 0) {
      setFieldErrors(nextFieldErrors);
      return;
    }

    setFieldErrors({});
    setFormError("");
    setSubmitting(true);
    try {
      await createLostReport({
        itemName: itemName.trim(),
        category,
        color,
        description: description.trim(),
        date,
        campus,
        place,
      });
      navigate("/my-reports", { state: { justReported: true } });
    } catch (err) {
      // 401: session expired. Field errors show inline; anything else is form-level.
      if (err instanceof ApiError && err.status === 401) {
        navigate("/login", { state: { from: { pathname: "/report" } } });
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
      <h2>Report a lost item</h2>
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
            label="Date lost *"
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
          label="Description *"
          name="description"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          error={fieldErrors.description}
          placeholder="Describe the item (brand, markings, contents...)"
          maxLength={MAX_DESCRIPTION}
        />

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
