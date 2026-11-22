export function createAdminRequests(apiRequest) {
  return {
    listAdminReports({ status } = {}) {
      const params = new URLSearchParams();
      if (status) params.set("status", status);
      const query = params.toString();
      return apiRequest(`/api/admin/reports${query ? `?${query}` : ""}`);
    },
    getAdminReport(id) {
      return apiRequest(`/api/admin/reports/${id}`);
    },
    removeReport(id, reason) {
      return apiRequest(`/api/admin/reports/${id}/remove`, { method: "POST", body: { reason } });
    },
  };
}
