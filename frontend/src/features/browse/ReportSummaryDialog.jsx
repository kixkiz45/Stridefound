import { useEffect, useRef, useState } from "react";
import { loadBrowseReport } from "./browseApi";
import { formatDate, SIDE_LABELS } from "./browseState.mjs";
import { useBrowseRequest } from "./useBrowseRequest";
import BrowseError from "./BrowseError";

// Keep the same loader between renders so the popup does not refetch for no reason.
const load = ({ id }) => loadBrowseReport(id);

export default function ReportSummaryDialog({ reportId, onClose, onLogin }) {
  const dialogRef = useRef(null);
  const [request, setRequest] = useState(() => ({ id: reportId }));
  const { loading, data: report, error } = useBrowseRequest(load, request);

  // Open the popup once and close it when this component is removed.
  useEffect(() => {
    const dialog = dialogRef.current;
    if (dialog && !dialog.open) dialog.showModal();
    return () => { if (dialog?.open) dialog.close(); };
  }, []);

  function handleClose(event) {
    // Ignore an old close event if React has already reopened the popup.
    if (!event.currentTarget.open) onClose();
  }

  return (
    <dialog ref={dialogRef} className="browse__dialog" aria-labelledby="browse-summary-title" onClose={handleClose}>
      <div className="browse__dialog-header">
        <h2 id="browse-summary-title">Item details</h2>
        <button type="button" className="browse__button" autoFocus onClick={() => dialogRef.current?.close()}>Close</button>
      </div>
      {loading && <p role="status">Loading item details...</p>}
      {error && <BrowseError error={error} onRetry={() => setRequest({ id: reportId })} onLogin={onLogin} />}
      {report && (
        <div className="browse__summary">
          <span className={`browse__badge browse__badge--${report.side.toLowerCase()}`}>{SIDE_LABELS[report.side]}</span>
          <h3>{report.itemName}</h3>
          <dl className="browse__meta">
            <div><dt>Status</dt><dd>Active</dd></div>
            <div><dt>Category</dt><dd>{report.category}</dd></div>
            <div><dt>Color</dt><dd>{report.color}</dd></div>
            <div><dt>Campus</dt><dd>{report.campus}</dd></div>
            <div><dt>Location</dt><dd>{report.place}</dd></div>
            <div><dt>{report.side === "FOUND" ? "Date found" : "Date lost"}</dt><dd>{formatDate(report.date)}</dd></div>
          </dl>
          {report.description && (
            <>
              <h4>Description</h4>
              <p className="browse__full-description">{report.description}</p>
            </>
          )}
          <p className="browse__note">This is a read-only item summary. Contact and return instructions are not available here yet.</p>
        </div>
      )}
    </dialog>
  );
}
