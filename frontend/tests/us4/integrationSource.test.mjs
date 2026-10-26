import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import test from "node:test";

const source = (path) => readFile(new URL(`../../${path}`, import.meta.url), "utf8");

test("Browse is mounted inside the existing login guard", async () => {
  const app = await source("src/App.jsx");
  assert.match(app, /path="\/browse"[\s\S]*?<ProtectedRoute>\s*<BrowsePage\s*\/>\s*<\/ProtectedRoute>/);
  assert.doesNotMatch(app, /ComingSoonPage title="Browse"/);
});
test("Home, account and report routes still exist", async () => {
  const app = await source("src/App.jsx");
  for (const route of ["/login", "/create-account", "/", "/report", "/my-reports", "/my-reports/:id/matches"]) assert.ok(app.includes(`path="${route}"`));
});
test("Browse uses shared dropdowns and shared authenticated request", async () => {
  assert.match(await source("src/features/browse/BrowseFilters.jsx"), /constants\/reportOptions/);
  assert.match(await source("src/features/browse/browseApi.js"), /apiRequest.*from "..\/..\/api\/client"/);
});
test("modal ignores a close event from a previous Strict Mode cleanup", async () => {
  assert.match(await source("src/features/browse/ReportSummaryDialog.jsx"), /if \(!event.currentTarget.open\) onClose\(\)/);
});
