import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import MatchCard from './MatchCard.jsx'
import { fetchPossibleMatches } from './matchingApi.js'
import { formatType } from './formatters.js'
import './possibleMatches.css'
// Details reuses Browse's read-only item popup (Story 4), so both pages show items the same way.
import ReportSummaryDialog from '../browse/ReportSummaryDialog'
import '../browse/browse.css'

/**
 * Story 5 - Possible matches (Screen Sketch 8).
 *
 * Route: /my-reports/:id/matches (App.jsx, inside ProtectedRoute). My Reports links here
 * with "View possible matches" on each Active lost report.
 * The shared AppLayout already wraps every page in <main> and shows the Header, so this
 * page is a <section> and only draws its own content.
 *
 * Optional props (used by the browser preview and tests):
 *   reportId     overrides the :id from the URL
 *   loadMatches  overrides the API call
 */
export default function PossibleMatchesPage({ reportId: reportIdProp, loadMatches = fetchPossibleMatches }) {
  const params = useParams()
  const reportId = reportIdProp ?? params.id
  const navigate = useNavigate()
  const [detailsId, setDetailsId] = useState(null)

  const [state, setState] = useState({ status: 'loading', data: null, error: null })
  const [announcement, setAnnouncement] = useState('')
  // Each request gets a number; answers to older requests are ignored, so a slow
  // first load can never overwrite a newer Refresh.
  const latestRequest = useRef(0)

  const load = useCallback(
    async (isRefresh) => {
      const requestNumber = ++latestRequest.current
      setState((previous) => ({ ...previous, status: isRefresh ? 'refreshing' : 'loading', error: null }))
      try {
        const data = await loadMatches(reportId)
        if (requestNumber !== latestRequest.current) return
        setState({ status: 'ready', data, error: null })
        const count = data.matches.length
        setAnnouncement(
          count === 0 ? 'No matches found.' : `${count} possible ${count === 1 ? 'match' : 'matches'} found.`,
        )
      } catch (error) {
        if (requestNumber !== latestRequest.current) return
        setState((previous) => ({ ...previous, status: 'error', error }))
        setAnnouncement('Matches could not be loaded.')
      }
    },
    [reportId, loadMatches],
  )

  useEffect(() => {
    load(false)
    // Leaving the page makes any answer still on its way "old", so it is ignored.
    return () => {
      latestRequest.current += 1
    }
  }, [load])

  const { status, data, error } = state
  const busy = status === 'loading' || status === 'refreshing'
  // The limits come from the server (app.matching.* settings), so they are only shown once known.
  const minimumScore = data?.minimumScore
  const maxResults = data?.maxResults
  const otherSide = data?.type === 'FOUND' ? 'lost' : 'found'

  // Same as Browse: an expired session sends you to Log in, then back here.
  function logInAgain() {
    navigate('/login', { replace: true, state: { from: { pathname: `/my-reports/${reportId}/matches` } } })
  }

  return (
    <section className="pm-page" aria-labelledby="pm-title" aria-busy={busy}>
      <h2 id="pm-title" className="pm-title">
        Possible matches
      </h2>

      {data && (
        <p className="pm-for">
          For my {formatType(data.type).toLowerCase()} report: {data.itemName}
        </p>
      )}

      <div className="pm-toolbar">
        <button type="button" className="pm-button pm-button-primary" onClick={() => load(true)} disabled={busy}>
          {status === 'refreshing' ? 'Refreshing…' : 'Refresh'}
        </button>
        {data && (
          <p className="pm-limits">
            Up to {maxResults} results | {minimumScore}/100 or higher
          </p>
        )}
      </div>

      <p className="pm-visually-hidden" role="status" aria-live="polite">
        {announcement}
      </p>

      {status === 'loading' && <p className="pm-note">Checking for matches…</p>}

      {status === 'error' && (
        <div className="pm-alert" role="alert">
          <p className="pm-alert-title">{error?.message ?? 'Matches could not be loaded.'}</p>
          <p>This is a loading problem, not a result. It does not mean there are no matches.</p>
        </div>
      )}

      {data && status !== 'error' && data.matches.length === 0 && (
        <div className="pm-empty">
          <p className="pm-empty-title">No matches yet</p>
          <p>
            None of the current {otherSide} reports score {minimumScore}/100 or higher for this item. Your report is
            still saved and active. Check again later, correct its details in My Reports, or browse reports yourself.
          </p>
        </div>
      )}

      {data && status !== 'error' && data.matches.length > 0 && (
        <ol className="pm-list" aria-label="Suggested matches, highest similarity first">
          {data.matches.map((match) => (
            <MatchCard key={match.reportId} match={match} onOpenDetails={setDetailsId} />
          ))}
        </ol>
      )}

      <p className="pm-footer">
        <Link to="/my-reports" className="pm-link">
          Back to My Reports
        </Link>
      </p>

      <p className="pm-footer">
        Not your item?{' '}
        <Link to="/browse" className="pm-link">
          Browse reports
        </Link>{' '}
        or check again later. Scores show similarity, not proof of ownership.
      </p>

      {detailsId !== null && (
        <ReportSummaryDialog
          key={detailsId}
          reportId={detailsId}
          onClose={() => setDetailsId(null)}
          onLogin={logInAgain}
        />
      )}
    </section>
  )
}
