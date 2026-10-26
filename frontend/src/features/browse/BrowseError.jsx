// An expired login needs a sign-in, not another search request.
export default function BrowseError({ error, onRetry, onLogin }) {
  const expired = error?.status === 401;
  // Do not offer Retry for a report that is no longer available.
  const missing = error?.status === 404;
  const message = expired
    ? "Your session has ended. Log in again to view reports."
    : error?.message || "Unable to load reports. Please try again.";
  return (
    <div className="browse__error" role="alert">
      <p>{message}</p>
      {expired ? (
        <button type="button" className="browse__button" onClick={onLogin}>Log in again</button>
      ) : !missing && onRetry ? (
        <button type="button" className="browse__button" onClick={onRetry}>Try again</button>
      ) : null}
    </div>
  );
}
