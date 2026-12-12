import { useEffect, useRef } from "react";
import { formatDate } from "../browse/browseState.mjs";
import { STATUS_LABELS, SIDE_LABELS } from "./myReportsState.mjs";
import "../browse/browse.css";

export default function MyReportDetailsDialog({ report, onClose }) {
  const dialogRef = useRef(null);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (dialog && !dialog.open) dialog.showModal();
    return () => {
      if (dialog?.open) dialog.close();
    };
  }, []);

  function handleClose(event) {
    if (!event.currentTarget.open) onClose();
  }

  return (
    <dialog ref={dialogRef} className="browse__dialog" aria-labelledby="my-report-details-title" onClose={handleClose}>
      <div className="browse__dialog-header">
        <h2 id="my-report-details-title">Item details</h2>
        <button type="button" className="browse__button" autoFocus onClick={() => dialogRef.current?.close()}>
          Close
        </button>
      </div>
      <div className="browse__summary">
        <span className={`browse__badge browse__badge--${report.side.toLowerCase()}`}>{SIDE_LABELS[report.side]}</span>
        <h3>{report.itemName}</h3>
        <dl className="browse__meta">
          <div>
            <dt>Status</dt>
            <dd>{STATUS_LABELS[report.status] ?? report.status}</dd>
          </div>
          <div>
            <dt>Category</dt>
            <dd>{report.category}</dd>
          </div>
          <div>
            <dt>Color</dt>
            <dd>{report.color}</dd>
          </div>
          <div>
            <dt>Campus</dt>
            <dd>{report.campus}</dd>
          </div>
          <div>
            <dt>Location</dt>
            <dd>{report.place}</dd>
          </div>
          <div>
            <dt>{report.side === "FOUND" ? "Date found" : "Date lost"}</dt>
            <dd>{formatDate(report.date)}</dd>
          </div>
        </dl>
        {report.description && (
          <>
            <h4>Description</h4>
            <p className="browse__full-description">{report.description}</p>
          </>
        )}
        {report.status === "REMOVED" && report.removalReason && (
          <>
            <h4>Removal reason</h4>
            <p className="browse__full-description">{report.removalReason}</p>
          </>
        )}
        {report.side === "FOUND" && (report.pickupInstructions || report.shareEmail) && (
          <>
            <h4>Return this item</h4>
            {report.pickupInstructions && <p className="browse__full-description">{report.pickupInstructions}</p>}
            {report.shareEmail && <p className="browse__note">Your university email is shared on this report.</p>}
          </>
        )}
      </div>
    </dialog>
  );
}
