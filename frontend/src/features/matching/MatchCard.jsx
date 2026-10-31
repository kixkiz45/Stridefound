import { formatPlace, formatShortDate, formatType } from './formatters.js'

// One suggestion. Contact details are never shown here.
// Details asks the page to open the item-details popup (the same one Browse uses).
export default function MatchCard({ match, onOpenDetails }) {
  const headingId = `match-${match.reportId}-title`
  return (
    <li className="pm-card" aria-labelledby={headingId}>
      <div className="pm-card-top">
        <h3 id={headingId} className="pm-card-title">
          {match.itemName} — {formatType(match.type)}
        </h3>
        <p className="pm-score">Similarity: {match.score}/100</p>
      </div>
      <div className="pm-card-bottom">
        <div>
          <p className="pm-meta">
            {formatPlace(match.place, match.campus)} | {formatShortDate(match.date)}
          </p>
          <p className="pm-reason">{match.reason}</p>
        </div>
        <button
          type="button"
          className="pm-button pm-button-outline"
          onClick={() => onOpenDetails(match.reportId)}
          aria-label={`Details for ${match.itemName}`}
        >
          Details
        </button>
      </div>
    </li>
  )
}
