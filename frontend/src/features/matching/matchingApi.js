// Story 5 - client for GET /api/reports/{reportId}/matches.
// Uses the team's shared apiRequest (src/api/client.js), so the base URL, session cookie
// and error format are the same as every other page. Every call recalculates on the
// server, so "Refresh" just calls this again.
import { ApiError, apiRequest } from '../../api/client'

// Used when the server sends a status without a readable message (for example the
// login rules answer 401 with an empty body).
const FRIENDLY_MESSAGES = {
  401: 'Sign in to view possible matches.',
  403: 'You can only view matches for your own reports.',
  404: 'This report could not be found.',
  409: 'This report is closed, so it is no longer matched.',
  503: 'Matching is not available yet. Try again later.',
}

const GENERIC_MESSAGE = 'Something went wrong. Please try again.'

export async function fetchPossibleMatches(reportId) {
  try {
    return await apiRequest(`/api/reports/${encodeURIComponent(reportId)}/matches`)
  } catch (error) {
    const friendly = error instanceof ApiError ? FRIENDLY_MESSAGES[error.status] : undefined
    if (friendly && (!error.message || error.message === GENERIC_MESSAGE)) {
      throw new ApiError(friendly, error.status, error.fieldErrors)
    }
    throw error
  }
}
