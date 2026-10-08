import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import MatchCard from './MatchCard.jsx'
import { fetchPossibleMatches } from './matchingApi.js'
import { formatType } from './formatters.js'
import './possibleMatches.css'

/**
 * Story 5 - Possible matches (Screen Sketch 8).
 *
 * Route: /reports/:reportId/matches (added to App.jsx in step 4, inside ProtectedRoute).
 * The shared AppLayout already wraps every page in <main> and shows the Header, so this
 * page is a <section> and only draws its own content.
 *
 * Optional props (used by the browser preview and tests):
 *   reportId     overrides the id from the URL
 *   loadMatches  overrides the API call
 */
export default function PossibleMatchesPage({ reportId: reportIdProp, loadMatches = fetchPossibleMatches }) {
  const params = useParams()
  const reportId = reportIdProp ?? params.reportId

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
  const minimumScore = data?.minimumScore ?? 30
  const maxResults = data?.maxResults ?? 5
  const otherSide = data?.type === 'FOUND' ? 'lost' : 'found'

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
        <p className="pm-limits">
          Up to {maxResults} results | {minimumScore}/100 or higher
        </p>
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
            <MatchCard key={match.reportId} match={match} />
          ))}
        </ol>
      )}

      <p className="pm-footer">
        Not your item?{' '}
        <Link to="/browse" className="pm-link">
          Browse reports
        </Link>{' '}
        or check again later. Scores show similarity, not proof of ownership.
      </p>
    </section>
  )
}
