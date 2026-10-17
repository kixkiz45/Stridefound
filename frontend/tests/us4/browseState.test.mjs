import assert from "node:assert/strict";
import test from "node:test";
import {
  EMPTY_FILTERS, PAGE_SIZE, normalizeFilters, validateFilters, isDate,
  formatDate, searchPath, readBrowseReport, readBrowseResults,
} from "../../src/features/browse/browseState.mjs";

const item = () => ({ id: 1, side: "LOST", status: "ACTIVE", itemName: "Black wallet", category: "Wallet",
  color: "Black", description: "Leather wallet", date: "2026-09-10", campus: "NYC", place: "Library" });
const page = () => ({ items: [item()], page: 0, size: 6, totalItems: 1, totalPages: 1 });

test("empty filters and page size match the first Browse request", () => {
  assert.deepEqual(normalizeFilters(), EMPTY_FILTERS);
  assert.equal(PAGE_SIZE, 6);
  assert.equal(searchPath(), "/api/reports?page=0&size=6");
});
test("normalization trims values and does not mutate the form", () => {
  const original = { q: " wallet ", campus: " NYC ", dateFrom: " 2026-09-10 " };
  const next = normalizeFilters(original);
  assert.equal(next.q, "wallet"); assert.equal(next.campus, "NYC");
  assert.equal(next.dateFrom, "2026-09-10"); assert.equal(original.q, " wallet ");
});
test("only known filter keys go to the server", () => {
  assert.equal(new URLSearchParams(searchPath({ email: "private@pace.edu", status: "REMOVED" }).split("?")[1]).get("status"), null);
});
test("empty and same-day searches are valid", () => {
  assert.deepEqual(validateFilters({}), {});
  assert.deepEqual(validateFilters({ dateFrom: "2026-09-10", dateTo: "2026-09-10" }), {});
});
test("a reversed range has an end-date error", () => {
  assert.equal(validateFilters({ dateFrom: "2026-10-01", dateTo: "2026-09-01" }).dateTo,
    "End date must be on or after the start date.");
});
for (const date of ["2026-02-30", "2026-02-29", "2026-13-01", "2026-00-01", "0000-01-01", "2026-9-1", "bad", "2026-09-10T10:00:00Z"]) {
  test(`invalid date rejected: ${date}`, () => {
    assert.equal(isDate(date), false);
    assert.ok(validateFilters({ dateFrom: date }).dateFrom);
  });
}
for (const date of ["2024-02-29", "2026-09-10", "0001-01-01", "9999-12-31"]) {
  test(`valid calendar date: ${date}`, () => assert.equal(isDate(date), true));
}
test("either one-sided range is allowed", () => {
  assert.deepEqual(validateFilters({ dateFrom: "2026-09-10" }), {});
  assert.deepEqual(validateFilters({ dateTo: "2026-09-10" }), {});
});
test("all fields are preserved in the search URL", () => {
  const values = { q: "Wallet & keys / 100%_", side: "FOUND", category: "ID / Card", color: "Black", campus: "NYC", place: "Student Center", dateFrom: "2026-09-01", dateTo: "2026-09-10" };
  const params = new URLSearchParams(searchPath(values, 2).split("?")[1]);
  for (const [key, value] of Object.entries(values)) assert.equal(params.get(key), value);
  assert.equal(params.get("page"), "2"); assert.equal(params.get("size"), "6");
});
test("unknown side is rejected instead of becoming all types", () => assert.ok(validateFilters({ side: "BOTH" }).side));
test("maximum lengths are checked", () => {
  assert.ok(validateFilters({ q: "x".repeat(1001) }).q);
  for (const key of ["category", "color", "campus", "place"]) assert.ok(validateFilters({ [key]: "x".repeat(256) })[key]);
  assert.deepEqual(validateFilters({ q: "x".repeat(1000), place: "x".repeat(255) }), {});
});
for (const number of [-1, 1.5, NaN, Infinity, 100001, "1"]) {
  test(`invalid page rejected: ${number}`, () => assert.throws(() => searchPath({}, number), /Invalid result page/));
}
test("invalid date never produces a request URL", () => assert.throws(() => searchPath({ dateFrom: "bad" })));
test("formatting keeps the report's calendar day", () => assert.equal(formatDate("2026-09-10"), "Sep 10, 2026"));
test("formatting bad dates is safe", () => assert.equal(formatDate("bad"), "Date unavailable"));
test("report response is read-only and omits any added owner/contact fields", () => {
  const raw = { ...item(), owner: { email: "private@pace.edu" }, email: "private@pace.edu", passwordHash: "hidden", contact: "hidden" };
  assert.deepEqual(readBrowseReport(raw), item());
  assert.equal(raw.email, "private@pace.edu");
});
for (const status of ["RESOLVED", "WITHDRAWN", "REMOVED"]) {
  test(`inactive response rejected: ${status}`, () => assert.throws(() => readBrowseReport({ ...item(), status })));
}
for (const patch of [{ id: -1 }, { id: "1" }, { id: Number.MAX_SAFE_INTEGER + 1 }, { date: "bad" }, { category: null }, { side: "BOTH" }]) {
  test(`invalid report shape: ${JSON.stringify(patch)}`, () => assert.throws(() => readBrowseReport({ ...item(), ...patch })));
}
test("valid paged response is accepted", () => assert.deepEqual(readBrowseResults(page()), page()));
test("empty result and out-of-range page have valid distinct shapes", () => {
  assert.equal(readBrowseResults({ items: [], page: 0, size: 6, totalItems: 0, totalPages: 0 }).totalItems, 0);
  assert.equal(readBrowseResults({ items: [], page: 100, size: 6, totalItems: 9, totalPages: 2 }).totalItems, 9);
});
for (const patch of [{ items: null }, { totalItems: -1 }, { size: 0 }, { size: 61 }, { totalPages: 8 }, { page: -1 }, { items: [item(), item()], totalItems: 2 }]) {
  test(`invalid page shape: ${JSON.stringify(patch)}`, () => assert.throws(() => readBrowseResults({ ...page(), ...patch })));
}
test("extra list-level fields are omitted", () => assert.equal(readBrowseResults({ ...page(), secret: "hidden" }).secret, undefined));
