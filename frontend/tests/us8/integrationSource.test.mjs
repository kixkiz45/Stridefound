import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import test from "node:test";

const source = (path) => readFile(new URL(`../../${path}`, import.meta.url), "utf8");

test("admin review route is mounted inside the admin guard", async () => {
  const app = await source("src/App.jsx");
  assert.match(app, /path="\/admin\/reports"[\s\S]*?<AdminRoute>\s*<AdminReviewPage\s*\/>\s*<\/AdminRoute>/);
});

test("admin tab is only shown to admins", async () => {
  const header = await source("src/components/layout/Header.jsx");
  assert.match(header, /isAdmin\(user\)\s*&&\s*\(\s*<NavLink to="\/admin\/reports"/);
});

test("admin guard redirects guests to login and non-admins home", async () => {
  const guard = await source("src/components/routing/AdminRoute.jsx");
  assert.match(guard, /to="\/login"/);
  assert.match(guard, /!isAdmin\(user\)[\s\S]*?to="\/"/);
});

test("admin api uses the shared authenticated request", async () => {
  assert.match(await source("src/api/adminApi.js"), /apiRequest.*from "\.\/client"/);
});
