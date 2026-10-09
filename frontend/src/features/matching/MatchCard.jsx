import { Link } from 'react-router-dom'
import { formatPlace, formatShortDate, formatType } from './formatters.js'

// One suggestion. Contact details are never shown here - only on the details page.
export default function MatchCard({ match }) {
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
        <Link
          to={`/reports/${match.reportId}`}
          className="pm-button pm-button-outline"
          aria-label={`Details for ${match.itemName}`}
        >
          Details
        </Link>
      </div>
    </li>
  )
}
