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

/*
 * POST /api/reports/found. Saves an Active found report under the logged-in user.
 * Needs pickupInstructions or shareEmail; otherwise fieldErrors.contactMethodProvided.
 */
export function createFoundReport({
  itemName,
  category,
  color,
  description,
  date,
  campus,
  place,
  pickupInstructions,
  shareEmail,
}) {
  return apiRequest("/api/reports/found", {
    method: "POST",
    body: {
      itemName,
      category,
      color,
      description,
      date,
      campus,
      place,
      pickupInstructions,
      shareEmail,
    },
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

/*
 * PUT /api/reports/{id}. Full-replacement edit of one of the caller's own Active
 * reports; side and status are not editable. Returns the updated ReportResponse.
 * Same validation/contact-method rules as creating a report; failures come back
 * as ApiError.fieldErrors or (contact method) ApiError.message.
 */
export function updateReport(id, { itemName, category, color, description, date, campus, place, pickupInstructions, shareEmail }) {
  return apiRequest(`/api/reports/${id}`, {
    method: "PUT",
    body: { itemName, category, color, description, date, campus, place, pickupInstructions, shareEmail },
  });
}

// POST /api/reports/{id}/withdraw. Withdraws one of the caller's own Active reports.
export function withdrawReport(id) {
  return apiRequest(`/api/reports/${id}/withdraw`, { method: "POST" });
}
