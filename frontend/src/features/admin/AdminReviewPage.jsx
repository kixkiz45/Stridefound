import { useEffect, useState } from "react";
import { ApiError } from "../../api/client";
import { listAdminReports, removeReport } from "../../api/adminApi";
import FormError from "../../components/form/FormError";
import TextAreaField from "../../components/form/TextAreaField";
import { SIDE_LABELS, STATUS_LABELS } from "../my-reports/myReportsState.mjs";
import {
  REASON_MAX_LENGTH,
  STATUS_FILTERS,
  canRemove,
  replaceReport,
  reportLabel,
  validateReason,
} from "./adminReviewState.mjs";
import "../../styles/auth-forms.css";
import "../../pages/MyReportsPage.css";
import "./adminReview.css";

export default function AdminReviewPage() {
  const [status, setStatus] = useState("");
  const [reports, setReports] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [selectedId, setSelectedId] = useState(null);
  const [reason, setReason] = useState("");
  const [reasonError, setReasonError] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);

  const selected = reports.find((report) => report.id === selectedId) ?? null;

  useEffect(() => {
    let cancelled = false;
    listAdminReports({ status })
      .then((data) => {
        if (!cancelled) {
          setReports(data ?? []);
          setError("");
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err instanceof ApiError ? err.message : "Unable to load reports.");
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [status, reloadKey]);

  function clearSelection() {
    setSelectedId(null);
    setReason("");
    setReasonError("");
  }

  function handleStatusChange(event) {
    setStatus(event.target.value);
    setLoading(true);
    setNotice("");
    clearSelection();
  }

  function handleView(id) {
    setSelectedId(id);
    setReason("");
    setReasonError("");
    setNotice("");
    setError("");
  }

  async function handleRemove(event) {
    event.preventDefault();
    const message = validateReason(reason);
    if (message) {
      setReasonError(message);
      return;
    }
    setSubmitting(true);
    setError("");
    setReasonError("");
    try {
      const updated = await removeReport(selected.id, reason.trim());
      setReports((prev) => replaceReport(prev, updated));
      setNotice(`Removed "${reportLabel(updated)}".`);
      clearSelection();
    } catch (err) {
      if (err instanceof ApiError && err.fieldErrors?.reason) {
        setReasonError(err.fieldErrors.reason);
      } else {
        setError(err instanceof ApiError ? err.message : "Unable to remove this report.");
        if (err instanceof ApiError && err.status === 409) {
          setLoading(true);
          setReloadKey((key) => key + 1);
        }
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="admin-review">
      <h2>Admin review</h2>
      {notice && (
        <p className="form-info" role="status">
          {notice}
        </p>
      )}
      <FormError message={error} />

      <div className="field">
        <label htmlFor="admin-status">Status</label>
        <select id="admin-status" className="admin-review__select" value={status} onChange={handleStatusChange}>
          {STATUS_FILTERS.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
      </div>

      {loading && <p>Loading reports...</p>}
      {!loading && !error && reports.length === 0 && <p>No reports match this status.</p>}
      {reports.length > 0 && (
        <table className="admin-review__table">
          <thead>
            <tr>
              <th scope="col">Item</th>
              <th scope="col">Status</th>
              <th scope="col">Action</th>
            </tr>
          </thead>
          <tbody>
            {reports.map((report) => (
              <tr key={report.id} className={report.id === selectedId ? "admin-review__row--selected" : undefined}>
                <td>{reportLabel(report)}</td>
                <td>
                  <span className={`status-badge status-badge--${report.status.toLowerCase()}`}>
                    {STATUS_LABELS[report.status] ?? report.status}
                  </span>
                </td>
                <td>
                  <button type="button" className="admin-review__view" onClick={() => handleView(report.id)}>
                    View
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}

      {selected && (
        <form className="admin-review__panel" onSubmit={handleRemove} noValidate>
          <h3>Selected report: {reportLabel(selected)}</h3>
          <dl className="admin-review__details">
            <div>
              <dt>Type</dt>
              <dd>{SIDE_LABELS[selected.side] ?? selected.side}</dd>
            </div>
            <div>
              <dt>Category</dt>
              <dd>{selected.category}</dd>
            </div>
            <div>
              <dt>Color</dt>
              <dd>{selected.color}</dd>
            </div>
            <div>
              <dt>Location</dt>
              <dd>
                {selected.place}, {selected.campus}
              </dd>
            </div>
            <div>
              <dt>Date</dt>
              <dd>{selected.date}</dd>
            </div>
            <div>
              <dt>Posted by</dt>
              <dd>
                {selected.ownerName} ({selected.ownerEmail})
              </dd>
            </div>
            {selected.description && (
              <div>
                <dt>Description</dt>
                <dd>{selected.description}</dd>
              </div>
            )}
            {selected.status === "REMOVED" && (
              <>
                <div>
                  <dt>Removal reason</dt>
                  <dd>{selected.removalReason}</dd>
                </div>
                <div>
                  <dt>Removed by</dt>
                  <dd>{selected.removedByName}</dd>
                </div>
              </>
            )}
          </dl>

          {canRemove(selected) ? (
            <>
              <TextAreaField
                label="Removal reason *"
                name="removal-reason"
                value={reason}
                onChange={(event) => setReason(event.target.value)}
                error={reasonError}
                maxLength={REASON_MAX_LENGTH}
                rows={3}
              />
              <div className="admin-review__actions">
                <button type="submit" className="admin-review__remove" disabled={submitting}>
                  {submitting ? "Removing..." : "Remove report"}
                </button>
                <button type="button" className="admin-review__cancel" onClick={clearSelection} disabled={submitting}>
                  Cancel
                </button>
              </div>
            </>
          ) : (
            <>
              <p className="form-info">Only active reports can be removed.</p>
              <div className="admin-review__actions">
                <button type="button" className="admin-review__cancel" onClick={clearSelection}>
                  Close
                </button>
              </div>
            </>
          )}
        </form>
      )}
    </div>
  );
}
