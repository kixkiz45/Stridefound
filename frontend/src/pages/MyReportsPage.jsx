import { useEffect, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { ApiError } from "../api/client";
import { getMyReports } from "../api/reportApi";
import FormError from "../components/form/FormError";
import "../styles/auth-forms.css";
import "./MyReportsPage.css";

const STATUS_LABELS = {
  ACTIVE: "Active",
  RESOLVED: "Resolved",
  WITHDRAWN: "Withdrawn",
  REMOVED: "Removed",
};

const SIDE_LABELS = { LOST: "Lost", FOUND: "Found" };

// Lists the logged-in user's reports (all statuses, newest first from the backend).
export default function MyReportsPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const [reports, setReports] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  // Router state survives a reload, so keep the flag locally and clear it from history.
  const [justReported] = useState(() => location.state?.justReported ?? null);

  useEffect(() => {
    if (location.state?.justReported) {
      navigate(location.pathname, { replace: true, state: null });
    }
  }, [location, navigate]);

  useEffect(() => {
    // Ignore the response if the page unmounts before the request finishes.
    let cancelled = false;
    getMyReports()
      .then((data) => {
        if (!cancelled) setReports(data ?? []);
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err instanceof ApiError ? err.message : "Unable to load your reports.");
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, []);

  return (
    <div className="my-reports">
      <h2>My Reports</h2>
      {justReported && (
        <p className="form-info" role="status">
          {justReported === "found"
            ? "Your found report was submitted. The owner can now find it."
            : "Your report was submitted. You can check for possible matches below."}
        </p>
      )}
      <FormError message={error} />
      {loading && <p>Loading your reports...</p>}
      {!loading && !error && reports.length === 0 && (
        <p>
          You have no reports yet. <Link to="/report?type=lost">Report a lost item</Link>.
        </p>
      )}
      <ul className="my-reports__list">
        {reports.map((report) => (
          <li key={report.id} className="report-item">
            <div className="report-item__header">
              <h3>{report.itemName}</h3>
              {/* Badge colors per status are in MyReportsPage.css (see color-theme.md). */}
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
            {/* Only active lost reports can check for matches. The route is built from
                the id; the backend's matchesLink (an API path) is not used. */}
            {report.side === "LOST" && report.status === "ACTIVE" && (
              <Link className="report-item__link" to={`/my-reports/${report.id}/matches`}>
                View possible matches
              </Link>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}
