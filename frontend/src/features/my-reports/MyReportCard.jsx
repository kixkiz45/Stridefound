import { useState } from "react";
import { Link } from "react-router-dom";
import { STATUS_LABELS, SIDE_LABELS, canEdit, canWithdraw, canViewMatches } from "./myReportsState.mjs";
import MyReportDetailsDialog from "./MyReportDetailsDialog";

export default function MyReportCard({ report, onWithdraw }) {
  const [showDetails, setShowDetails] = useState(false);

  function handleWithdraw() {
    if (window.confirm("Withdraw this report? You can still view it in your history.")) {
      onWithdraw(report.id);
    }
  }

  return (
    <li className="report-item">
      <div className="report-item__header">
        <h3>{report.itemName}</h3>
        <span className={`status-badge status-badge--${report.status.toLowerCase()}`}>
          {STATUS_LABELS[report.status] ?? report.status}
        </span>
      </div>
      <p className="report-item__meta">
        {SIDE_LABELS[report.side] ?? report.side} | {report.category} | {report.color}
      </p>
      <p className="report-item__meta">
        {report.place}, {report.campus} | {report.date}
      </p>
      {report.description && <p>{report.description}</p>}
      {report.status === "REMOVED" && report.removalReason && (
        <p className="report-item__meta">Removed by an admin: {report.removalReason}</p>
      )}

      <div className="report-item__actions">
        <div className="report-item__actions-group">
          <button type="button" className="report-item__action" onClick={() => setShowDetails(true)}>
            View
          </button>
          {canEdit(report) && (
            <Link className="report-item__action" to={`/my-reports/${report.id}/edit`} state={{ report }}>
              Edit
            </Link>
          )}
          {canViewMatches(report) && (
            <Link className="report-item__action" to={`/my-reports/${report.id}/matches`}>
              Matches
            </Link>
          )}
        </div>
        <div className="report-item__actions-group">
          {canWithdraw(report) && (
            <button type="button" className="report-item__action" onClick={handleWithdraw}>
              Withdraw
            </button>
          )}
          {canEdit(report) && (
            <button
              type="button"
              className="report-item__action report-item__action--gold"
              disabled
              title="Coming soon"
            >
              Mark resolved
            </button>
          )}
        </div>
      </div>

      {showDetails && <MyReportDetailsDialog report={report} onClose={() => setShowDetails(false)} />}
    </li>
  );
}
