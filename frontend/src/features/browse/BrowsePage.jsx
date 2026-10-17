import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import { loadBrowsePage } from "./browseApi";
import { EMPTY_FILTERS, normalizeFilters, validateFilters } from "./browseState.mjs";
import { useBrowseRequest } from "./useBrowseRequest";
import BrowseFilters from "./BrowseFilters";
import BrowseCard from "./BrowseCard";
import BrowseError from "./BrowseError";
import ReportSummaryDialog from "./ReportSummaryDialog";
import "./browse.css";

export default function BrowsePage() {
  const navigate = useNavigate();
  const { logout } = useAuth();
  // Keep the edited fields separate from the last submitted search.
  const [fields, setFields] = useState(() => ({ ...EMPTY_FILTERS }));
  const [fieldErrors, setFieldErrors] = useState({});
  const [request, setRequest] = useState(() => ({ filters: { ...EMPTY_FILTERS }, page: 0 }));
  const [selectedId, setSelectedId] = useState(null);
  const { loading, data, error } = useBrowseRequest(loadBrowsePage, request);

  // Reset the location when the campus changes so the filters do not conflict.
  function changeField(name, value) {
    setFields((previous) => ({ ...previous, [name]: value, ...(name === "campus" ? { place: "" } : {}) }));
    setFieldErrors({});
  }

  function search(event) {
    event.preventDefault();
    const errors = validateFilters(fields);
    setFieldErrors(errors);
    if (Object.keys(errors).length) return;
    setSelectedId(null);
    // Start a new search on page one, even if the last search was on a later page.
    setRequest({ filters: normalizeFilters(fields), page: 0 });
  }

  // Clear the fields, errors and open item, then load all active reports again.
  function reset() {
    setFields({ ...EMPTY_FILTERS });
    setFieldErrors({});
    setSelectedId(null);
    setRequest({ filters: { ...EMPTY_FILTERS }, page: 0 });
  }

  async function logInAgain() {
    // Clear the old login state before sending the user back to the login page.
    try { await logout(); } catch { /* The shared logout still clears the local user if the request fails. */ }
    navigate("/login", { replace: true, state: { from: { pathname: "/browse" } } });
  }

  // Show backend validation errors along with the checks from this form.
  const responseErrors = error?.fieldErrors ?? {};
  const errors = { ...responseErrors, ...fieldErrors };
  const start = data?.items.length ? data.page * data.size + 1 : 0;
  const end = data ? data.page * data.size + data.items.length : 0;

  return (
    <div className="browse">
      <div className="browse__heading">
        <h2>Browse items</h2>
        <p>Search active lost and found reports from students and faculty.</p>
      </div>
      <BrowseFilters values={fields} errors={errors} onChange={changeField} onSubmit={search} onReset={reset} loading={loading} />
      <section className="browse__results" aria-labelledby="browse-results-heading" aria-busy={loading}>
        <div className="browse__results-heading">
          <h3 id="browse-results-heading">Results</h3>
          <p role="status" aria-live="polite">
            {loading ? "Loading reports..." : data?.totalItems ? (data.items.length ? `Showing ${start}–${end} of ${data.totalItems} reports` : `${data.totalItems} active reports`) : ""}
          </p>
        </div>
        {error && <BrowseError error={error} onRetry={() => setRequest({ ...request })} onLogin={logInAgain} />}
        {loading && <div className="browse__loading" aria-hidden="true">Loading active reports...</div>}
        {data && !data.items.length && (
          <div className="browse__empty">
            <h4>{data.totalItems === 0 ? "No reports found" : "No reports on this page"}</h4>
            <p>{data.totalItems === 0 ? "Try a different keyword or remove a filter. Reset shows all active reports." : "The list may have changed. Go back to the first page."}</p>
            {data.totalItems > 0 && <button className="browse__button" onClick={() => setRequest({ ...request, page: 0 })}>First page</button>}
          </div>
        )}
        {data && data.items.length > 0 && (
          <>
            <div className="browse__cards">
              {data.items.map((report) => <BrowseCard key={report.id} report={report} onOpen={setSelectedId} />)}
            </div>
            <nav className="browse__pagination" aria-label="Result pages">
              <button type="button" className="browse__button" disabled={data.page === 0}
                onClick={() => setRequest({ ...request, page: data.page - 1 })}>Previous</button>
              <span>Page {data.page + 1} of {data.totalPages}</span>
              <button type="button" className="browse__button" disabled={data.page + 1 >= data.totalPages}
                onClick={() => setRequest({ ...request, page: data.page + 1 })}>Next</button>
            </nav>
          </>
        )}
      </section>
      {selectedId !== null && <ReportSummaryDialog key={selectedId} reportId={selectedId} onClose={() => setSelectedId(null)} onLogin={logInAgain} />}
    </div>
  );
}
