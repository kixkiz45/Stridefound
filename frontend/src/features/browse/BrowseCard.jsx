import { formatDate, SIDE_LABELS } from "./browseState.mjs";

// Show the item summary on the card. View item opens its full read-only details.
export default function BrowseCard({ report, onOpen }) {
  return (
    <article className="browse__card">
      <div className="browse__card-top">
        <span className={`browse__badge browse__badge--${report.side.toLowerCase()}`}>{SIDE_LABELS[report.side]}</span>
        <span className="browse__active">Active</span>
      </div>
      <h3>{report.itemName}</h3>
      {report.description && <p className="browse__description">{report.description}</p>}
      <dl className="browse__meta">
        <div><dt>Category</dt><dd>{report.category}</dd></div>
        <div><dt>Color</dt><dd>{report.color}</dd></div>
        <div><dt>Location</dt><dd>{report.place}, {report.campus}</dd></div>
        <div><dt>{report.side === "FOUND" ? "Date found" : "Date lost"}</dt><dd>{formatDate(report.date)}</dd></div>
      </dl>
      <button className="browse__button browse__view" type="button" onClick={() => onOpen(report.id)}
        aria-label={`View item: ${report.itemName}`}>View item</button>
    </article>
  );
}
