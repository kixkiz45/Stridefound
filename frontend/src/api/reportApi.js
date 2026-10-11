import { apiRequest } from "./client";

export function createLostReport({ itemName, category, color, description, date, campus, place }) {
  return apiRequest("/api/reports/lost", {
    method: "POST",
    body: { itemName, category, color, description, date, campus, place },
  });
}

export function getMyReports() {
  return apiRequest("/api/reports/mine");
}

export function getMatches(reportId) {
  return apiRequest(`/api/reports/${reportId}/matches`);
}
