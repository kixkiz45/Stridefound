import { useEffect, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { ApiError } from "../api/client";
import { getMyReports, withdrawReport } from "../api/reportApi";
import FormError from "../components/form/FormError";
import MyReportCard from "../features/my-reports/MyReportCard";
import { TABS, filterByStatus } from "../features/my-reports/myReportsState.mjs";
import "../styles/auth-forms.css";
import "./MyReportsPage.css";

export default function MyReportsPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const [reports, setReports] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [tab, setTab] = useState("All");
  const [justReported] = useState(() => location.state?.justReported ?? null);

  useEffect(() => {
    if (location.state?.justReported) {
      navigate(location.pathname, { replace: true, state: null });
    }
  }, [location, navigate]);

  useEffect(() => {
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

  async function handleWithdraw(id) {
    try {
      const updated = await withdrawReport(id);
      setReports((prev) => prev.map((report) => (report.id === id ? updated : report)));
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Unable to withdraw this report.");
    }
  }

  const visibleReports = filterByStatus(reports, tab);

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

      <div className="my-reports__tabs" role="tablist">
        {TABS.map((tabName) => (
          <button
            key={tabName}
            type="button"
            role="tab"
            aria-selected={tab === tabName}
            className={tab === tabName ? "my-reports__tab my-reports__tab--active" : "my-reports__tab"}
            onClick={() => setTab(tabName)}
          >
            {tabName}
          </button>
        ))}
      </div>

      {loading && <p>Loading your reports...</p>}
      {!loading && !error && reports.length === 0 && (
        <p>
          You have no reports yet. <Link to="/report?type=lost">Report a lost item</Link>.
        </p>
      )}
      {!loading && !error && reports.length > 0 && visibleReports.length === 0 && (
        <p>You have no {tab === "All" ? "" : tab.toLowerCase()} reports.</p>
      )}
      <ul className="my-reports__list">
        {visibleReports.map((report) => (
          <MyReportCard key={report.id} report={report} onWithdraw={handleWithdraw} />
        ))}
      </ul>
    </div>
  );
}
