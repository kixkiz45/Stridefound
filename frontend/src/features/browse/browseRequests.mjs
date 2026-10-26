import { readBrowseReport, readBrowseResults, searchPath } from "./browseState.mjs";

// Use the shared API request in the app and fake responses in the tests.
export function createBrowseRequests(request) {
  return {
    async loadPage({ filters, page }) {
      // Check the response before the page tries to display it.
      return readBrowseResults(await request(searchPath(filters, page)));
    },
    async loadReport(id) {
      // Stop invalid IDs here instead of sending a bad detail request.
      if (!Number.isSafeInteger(id) || id <= 0) throw new Error("Invalid report number.");
      return readBrowseReport(await request(`/api/reports/${id}`));
    },
  };
}
