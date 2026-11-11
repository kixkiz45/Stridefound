import { useEffect, useState } from "react";
import { useLocation, useNavigate, useParams } from "react-router-dom";
import { ApiError } from "../api/client";
import { getMyReports, updateReport } from "../api/reportApi";
import FormError from "../components/form/FormError";
import ReportForm from "../features/report/ReportForm";
import "../styles/auth-forms.css";

export default function EditReportPage() {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();

  const [report, setReport] = useState(() => {
    const stateReport = location.state?.report;
    return stateReport && String(stateReport.id) === id ? stateReport : null;
  });
  const [loading, setLoading] = useState(!report);
  const [error, setError] = useState("");

  useEffect(() => {
    if (report) return;
    let cancelled = false;
    getMyReports()
      .then((data) => {
        if (cancelled) return;
        const found = (data ?? []).find((r) => String(r.id) === id);
        if (!found) {
          setError("This report could not be found.");
        } else {
          setReport(found);
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err instanceof ApiError ? err.message : "Unable to load this report.");
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [id, report]);

  async function handleSubmit(values) {
    await updateReport(id, values);
    navigate("/my-reports", { state: { justEdited: true } });
  }

  if (loading) return <p>Loading report...</p>;

  if (error || !report) {
    return <FormError message={error || "This report could not be found."} />;
  }

  if (report.status !== "ACTIVE") {
    return <FormError message="Only Active reports can be edited." />;
  }

  return (
    <ReportForm
      isFound={report.side === "FOUND"}
      initialValues={report}
      submitLabel="Save changes"
      submittingLabel="Saving..."
      loginRedirectTo={{ pathname: `/my-reports/${id}/edit` }}
      onSubmit={handleSubmit}
    />
  );
}
