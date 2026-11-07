export const TABS = ["All", "Active", "Resolved", "Withdrawn", "Removed"];

export const STATUS_LABELS = {
  ACTIVE: "Active",
  RESOLVED: "Resolved",
  WITHDRAWN: "Withdrawn",
  REMOVED: "Removed",
};

export const SIDE_LABELS = { LOST: "Lost", FOUND: "Found" };

export function filterByStatus(reports, tab) {
  if (tab === "All") return reports;
  const status = tab.toUpperCase();
  return reports.filter((report) => report.status === status);
}

export function canEdit(report) {
  return report.status === "ACTIVE";
}

export function canWithdraw(report) {
  return report.status === "ACTIVE";
}

export function canViewMatches(report) {
  return report.side === "LOST" && report.status === "ACTIVE";
}
