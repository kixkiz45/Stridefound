import { apiRequest } from "./client";
import { createAdminRequests } from "../features/admin/adminReviewRequests.mjs";

export const { listAdminReports, getAdminReport, removeReport } = createAdminRequests(apiRequest);
