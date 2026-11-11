import { test } from "node:test";
import assert from "node:assert/strict";
import { filterByStatus, canEdit, canWithdraw, canViewMatches } from "../../src/features/my-reports/myReportsState.mjs";

const active = { id: 1, side: "LOST", status: "ACTIVE" };
const resolved = { id: 2, side: "FOUND", status: "RESOLVED" };
const withdrawn = { id: 3, side: "LOST", status: "WITHDRAWN" };
const removed = { id: 4, side: "FOUND", status: "REMOVED" };
const activeFound = { id: 5, side: "FOUND", status: "ACTIVE" };
const reports = [active, resolved, withdrawn, removed, activeFound];

test("filterByStatus: All returns every report unchanged", () => {
  assert.deepEqual(filterByStatus(reports, "All"), reports);
});

test("filterByStatus: each tab matches only its status", () => {
  assert.deepEqual(filterByStatus(reports, "Active"), [active, activeFound]);
  assert.deepEqual(filterByStatus(reports, "Resolved"), [resolved]);
  assert.deepEqual(filterByStatus(reports, "Withdrawn"), [withdrawn]);
  assert.deepEqual(filterByStatus(reports, "Removed"), [removed]);
});

test("canEdit and canWithdraw: only Active reports", () => {
  for (const report of reports) {
    assert.equal(canEdit(report), report.status === "ACTIVE");
    assert.equal(canWithdraw(report), report.status === "ACTIVE");
  }
});

test("canViewMatches: only Active Lost reports", () => {
  assert.equal(canViewMatches(active), true);
  assert.equal(canViewMatches(activeFound), false);
  assert.equal(canViewMatches(resolved), false);
  assert.equal(canViewMatches(withdrawn), false);
  assert.equal(canViewMatches(removed), false);
});
