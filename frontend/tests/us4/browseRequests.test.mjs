import assert from "node:assert/strict";
import test from "node:test";
import { createBrowseRequests } from "../../src/features/browse/browseRequests.mjs";

const item = { id: 7, side: "FOUND", status: "ACTIVE", itemName: "Wallet", category: "Wallet", color: "Black", description: "Leather wallet", date: "2026-09-10", campus: "NYC", place: "Library" };
const data = { items: [item], page: 0, size: 6, totalItems: 1, totalPages: 1 };

test("page loader uses the shared request and real reports endpoint", async () => {
  const paths = [];
  const api = createBrowseRequests(async (path) => { paths.push(path); return data; });
  assert.deepEqual(await api.loadPage({ filters: { q: "Wallet" }, page: 0 }), data);
  assert.deepEqual(paths, ["/api/reports?q=Wallet&page=0&size=6"]);
});
test("summary calls the numeric detail endpoint", async () => {
  const api = createBrowseRequests(async (path) => { assert.equal(path, "/api/reports/7"); return item; });
  assert.deepEqual(await api.loadReport(7), item);
});
test("rejected filters do not send a request", async () => {
  let called = false;
  const api = createBrowseRequests(async () => { called = true; return data; });
  await assert.rejects(api.loadPage({ filters: { dateFrom: "bad" }, page: 0 }));
  assert.equal(called, false);
});
test("invalid ids do not send a request", async () => {
  let called = false;
  const api = createBrowseRequests(async () => { called = true; return item; });
  for (const id of [0, -1, "1", NaN, 1.2]) await assert.rejects(api.loadReport(id));
  assert.equal(called, false);
});
for (const status of [0, 400, 401, 403, 404, 500]) {
  test(`shared API error ${status} reaches the page unchanged`, async () => {
    const error = Object.assign(new Error("Test failure"), { status, fieldErrors: { dateTo: "Check date" } });
    const api = createBrowseRequests(async () => { throw error; });
    await assert.rejects(api.loadPage({ filters: {}, page: 0 }), (actual) => actual === error);
    await assert.rejects(api.loadReport(7), (actual) => actual === error);
  });
}
test("bad server payload is not displayed as an empty result", async () => {
  const api = createBrowseRequests(async () => null);
  await assert.rejects(api.loadPage({ filters: {}, page: 0 }), /unexpected report list/);
});
test("request wrapper does not leak returned owner information", async () => {
  const api = createBrowseRequests(async () => ({ ...item, email: "owner@pace.edu", owner: { id: 1 } }));
  const safe = await api.loadReport(7);
  assert.equal(safe.email, undefined); assert.equal(safe.owner, undefined);
});
