// Keep the filter and response checks here so they can be tested without opening the page.
export const PAGE_SIZE = 6;
export const EMPTY_FILTERS = Object.freeze({
  q: "", side: "", category: "", color: "", campus: "", place: "", dateFrom: "", dateTo: "",
});
export const SIDE_LABELS = Object.freeze({ LOST: "Lost", FOUND: "Found" });

// Remove extra spaces and ignore fields that are not part of Browse.
export function normalizeFilters(values = {}) {
  return Object.fromEntries(Object.keys(EMPTY_FILTERS).map((key) => [key, String(values[key] ?? "").trim()]));
}

// Check the actual calendar date, not just the YYYY-MM-DD format.
export function isDate(value) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value) || value.startsWith("0000")) return false;
  const date = new Date(`${value}T12:00:00Z`);
  return !Number.isNaN(date.getTime()) && date.toISOString().slice(0, 10) === value;
}

// Keep these limits in line with the Java filter checks.
export function validateFilters(values) {
  const fields = normalizeFilters(values);
  const errors = {};
  for (const key of ["q", "category", "color", "campus", "place"]) {
    const max = key === "q" ? 1000 : 255;
    if (fields[key].length > max) errors[key] = `Use no more than ${max} characters.`;
  }
  if (fields.side && !Object.hasOwn(SIDE_LABELS, fields.side)) errors.side = "Type must be Lost or Found.";
  for (const key of ["dateFrom", "dateTo"]) {
    if (fields[key] && !isDate(fields[key])) errors[key] = "Use a valid date in YYYY-MM-DD format.";
  }
  if (!errors.dateFrom && !errors.dateTo && fields.dateFrom && fields.dateTo && fields.dateFrom > fields.dateTo) {
    errors.dateTo = "End date must be on or after the start date.";
  }
  return errors;
}

export function searchPath(values = {}, page = 0) {
  if (!Number.isInteger(page) || page < 0 || page > 100000) throw new Error("Invalid result page.");
  const errors = validateFilters(values);
  if (Object.keys(errors).length) throw new Error(Object.values(errors)[0]);
  // Leave blank filters out of the URL. Page numbers sent to Java start at 0.
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(normalizeFilters(values))) {
    if (value !== "") params.set(key, value);
  }
  params.set("page", String(page));
  params.set("size", String(PAGE_SIZE));
  return `/api/reports?${params.toString()}`;
}

export function formatDate(value) {
  if (!isDate(value)) return "Date unavailable";
  // Use local noon so the displayed date does not shift to the day before.
  return new Intl.DateTimeFormat("en-US", { month: "short", day: "numeric", year: "numeric" })
    .format(new Date(`${value}T12:00:00`));
}

export function readBrowseReport(value) {
  if (!value || !Number.isSafeInteger(value.id) || value.id <= 0 ||
      !Object.hasOwn(SIDE_LABELS, value.side) || value.status !== "ACTIVE" || !isDate(value.date) ||
      ["itemName", "category", "color", "description", "campus", "place"].some((key) => typeof value[key] !== "string")) {
    throw new Error("The server returned an unexpected report. Please try again.");
  }
  // Keep account and contact details out of the Browse results.
  const { id, side, status, itemName, category, color, description, date, campus, place } = value;
  return { id, side, status, itemName, category, color, description, date, campus, place };
}

// Reject a broken response instead of showing it as an empty search.
export function readBrowseResults(value) {
  if (!value || !Array.isArray(value.items) || !Number.isSafeInteger(value.totalItems) || value.totalItems < 0 ||
      !Number.isInteger(value.page) || value.page < 0 || !Number.isInteger(value.size) || value.size < 1 || value.size > 60 ||
      !Number.isInteger(value.totalPages) || value.totalPages !== Math.ceil(value.totalItems / value.size) ||
      value.items.length > value.size || value.items.length > value.totalItems) {
    throw new Error("The server returned an unexpected report list. Please try again.");
  }
  const items = value.items.map(readBrowseReport);
  if (new Set(items.map((item) => item.id)).size !== items.length) throw new Error("The report list contains duplicate items.");
  return { items, page: value.page, size: value.size, totalItems: value.totalItems, totalPages: value.totalPages };
}
