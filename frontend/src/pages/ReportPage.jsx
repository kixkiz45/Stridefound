import { useNavigate, useSearchParams } from "react-router-dom";
import { createFoundReport, createLostReport } from "../api/reportApi";
import ReportForm from "../features/report/ReportForm";

export default function ReportPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const isFound = searchParams.get("type") === "found";

  async function handleSubmit(values) {
    if (isFound) {
      await createFoundReport(values);
    } else {
      await createLostReport(values);
    }
    navigate("/my-reports", { state: { justReported: isFound ? "found" : true } });
  }

  return (
    <ReportForm
      key={isFound ? "found" : "lost"}
      isFound={isFound}
      submitLabel="Submit report"
      submittingLabel="Submitting..."
      loginRedirectTo={{ pathname: "/report", search: isFound ? "?type=found" : "" }}
      onSubmit={handleSubmit}
    />
  );
}
