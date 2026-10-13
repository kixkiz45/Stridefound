import { Link, useParams } from "react-router-dom";

/*
 * Placeholder until story 5 adds GET /api/reports/{id}/matches (the endpoint does
 * not exist yet and its response shape is not agreed).
 * To build per my-report-page-sketch.png: "For my lost report: {name}", a Refresh
 * button, up to 5 results scoring 30/100 or higher (highest first), each with item
 * name, location | date, a short reason, "Similarity: N/100" and a Details button,
 * plus a note that scores show similarity, not proof of ownership.
 */
export default function MatchesPage() {
  const { id } = useParams();

  return (
    <div className="my-reports">
      <h2>Possible matches</h2>
      <p className="form-info">
        Possible matches for report #{id} are not available yet. Please check
        again later.
      </p>
      <Link to="/my-reports">Back to My Reports</Link>
    </div>
  );
}
