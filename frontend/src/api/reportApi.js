import { apiRequest } from "./client";

/*
 * POST /api/reports/lost. Saves an Active lost report under the logged-in user and
 * returns the ReportResponse. Validation failures come back as ApiError.fieldErrors.
 */
export function createLostReport({ itemName, category, color, description, date, campus, place }) {
  return apiRequest("/api/reports/lost", {
    method: "POST",
    body: { itemName, category, color, description, date, campus, place },
  });
}

// GET /api/reports/mine. The user's reports in every status, newest first.
export function getMyReports() {
  return apiRequest("/api/reports/mine");
}

/*
 * GET /api/reports/{id}/matches. Not used yet: the endpoint is not implemented
 * (story 5) and its response shape is unconfirmed.
 */
export function getMatches(reportId) {
  return apiRequest(`/api/reports/${reportId}/matches`);
}
