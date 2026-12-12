import assert from "node:assert/strict";
import test from "node:test";
import {
  REASON_MAX_LENGTH,
  STATUS_FILTERS,
  canRemove,
  isAdmin,
  replaceReport,
  reportLabel,
  validateReason,
} from "../../src/features/admin/adminReviewState.mjs";
import { createAdminRequests } from "../../src/features/admin/adminReviewRequests.mjs";

test("status filter starts with all statuses and covers every status", () => {
  assert.deepEqual(
    STATUS_FILTERS.map((option) => option.value),
    ["", "ACTIVE", "RESOLVED", "WITHDRAWN", "REMOVED"],
  );
  assert.equal(STATUS_FILTERS[0].label, "All statuses");
});

test("isAdmin only accepts ADMIN users", () => {
  assert.equal(isAdmin({ userType: "ADMIN" }), true);
  assert.equal(isAdmin({ userType: "STUDENT" }), false);
  assert.equal(isAdmin({ userType: "FACULTY" }), false);
  assert.equal(isAdmin(null), false);
});

test("canRemove only for Active reports", () => {
  assert.equal(canRemove({ status: "ACTIVE" }), true);
  for (const status of ["RESOLVED", "WITHDRAWN", "REMOVED"]) assert.equal(canRemove({ status }), false);
});

test("validateReason requires a non-blank reason within the limit", () => {
  assert.notEqual(validateReason(""), "");
  assert.notEqual(validateReason("   "), "");
  assert.notEqual(validateReason(undefined), "");
  assert.equal(validateReason("Duplicate report."), "");
  assert.equal(validateReason("a".repeat(REASON_MAX_LENGTH)), "");
  assert.notEqual(validateReason("a".repeat(REASON_MAX_LENGTH + 1)), "");
});

test("reportLabel combines item name and side", () => {
  assert.equal(reportLabel({ itemName: "Black wallet", side: "LOST" }), "Black wallet — Lost");
  assert.equal(reportLabel({ itemName: "Black wallet", side: "FOUND" }), "Black wallet — Found");
});

test("replaceReport swaps only the matching report", () => {
  const reports = [
    { id: 1, status: "ACTIVE" },
    { id: 2, status: "ACTIVE" },
  ];
  const result = replaceReport(reports, { id: 2, status: "REMOVED" });
  assert.deepEqual(result, [
    { id: 1, status: "ACTIVE" },
    { id: 2, status: "REMOVED" },
  ]);
});

test("admin requests build the expected calls", async () => {
  const calls = [];
  const api = createAdminRequests(async (path, options) => {
    calls.push([path, options]);
    return null;
  });

  await api.listAdminReports();
  await api.listAdminReports({ status: "" });
  await api.listAdminReports({ status: "ACTIVE" });
  await api.getAdminReport(7);
  await api.removeReport(7, "Duplicate report.");

  assert.deepEqual(calls, [
    ["/api/admin/reports", undefined],
    ["/api/admin/reports", undefined],
    ["/api/admin/reports?status=ACTIVE", undefined],
    ["/api/admin/reports/7", undefined],
    ["/api/admin/reports/7/remove", { method: "POST", body: { reason: "Duplicate report." } }],
  ]);
});
