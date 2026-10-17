import { apiRequest } from "../../api/client";
import { createBrowseRequests } from "./browseRequests.mjs";

// Use the same backend address and login session as the other pages.
const browse = createBrowseRequests(apiRequest);
export const loadBrowsePage = browse.loadPage;
export const loadBrowseReport = browse.loadReport;
