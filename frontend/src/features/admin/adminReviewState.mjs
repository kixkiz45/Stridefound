import { SIDE_LABELS } from "../my-reports/myReportsState.mjs";

export const REASON_MAX_LENGTH = 500;

export const STATUS_FILTERS = [
  { value: "", label: "All statuses" },
  { value: "ACTIVE", label: "Active" },
  { value: "RESOLVED", label: "Resolved" },
  { value: "WITHDRAWN", label: "Withdrawn" },
  { value: "REMOVED", label: "Removed" },
];

export function isAdmin(user) {
  return user?.userType === "ADMIN";
}

// Only Active reports can be removed (the backend returns 409 otherwise).
export function canRemove(report) {
  return report?.status === "ACTIVE";
}

// Returns an error message, or "" when the reason is acceptable.
export function validateReason(text) {
  const reason = (text ?? "").trim();
  if (!reason) return "A removal reason is required.";
  if (reason.length > REASON_MAX_LENGTH) return `Reason must be ${REASON_MAX_LENGTH} characters or fewer.`;
  return "";
}

// "Black wallet — Lost"
export function reportLabel(report) {
  return `${report.itemName} — ${SIDE_LABELS[report.side] ?? report.side}`;
}

export function replaceReport(reports, updated) {
  return reports.map((report) => (report.id === updated.id ? updated : report));
}
