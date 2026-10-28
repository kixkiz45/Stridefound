import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import test from "node:test";
import { validate } from "../../src/features/report/reportValidation.mjs";

const valid = {
  itemName: "Black wallet",
  category: "Wallet",
  color: "Black",
  date: "2020-01-01",
  campus: "NYC",
  place: "Library",
  description: "Small black leather wallet.",
};

test("a complete found report with shared email is valid", () =>
  assert.deepEqual(validate({ ...valid, shareEmail: true }, true), {}));

test("a complete found report with pickup instructions only is valid", () =>
  assert.deepEqual(
    validate({ ...valid, shareEmail: false, pickupInstructions: "Front desk" }, true),
    {},
  ));

test("found report needs pickup instructions or shared email", () => {
  for (const pickupInstructions of ["", "   "]) {
    const errors = validate({ ...valid, shareEmail: false, pickupInstructions }, true);
    assert.deepEqual(Object.keys(errors), ["contactMethodProvided"]);
  }
});

test("found report rejects pickup instructions over 500 characters", () => {
  const errors = validate(
    { ...valid, shareEmail: true, pickupInstructions: "x".repeat(501) },
    true,
  );
  assert.ok(errors.pickupInstructions);
});

test("found report uses Date found wording and rejects future dates", () => {
  assert.equal(
    validate({ ...valid, date: "", shareEmail: true }, true).date,
    "Date found is required.",
  );
  assert.equal(
    validate({ ...valid, date: "2999-01-01", shareEmail: true }, true).date,
    "Date found must not be in the future.",
  );
});

test("found report still requires the shared fields", () => {
  const errors = validate(
    { ...valid, itemName: " ", category: "", color: "", campus: "", place: "", description: "" },
    true,
  );
  for (const key of ["itemName", "category", "color", "campus", "place"]) {
    assert.ok(errors[key], key);
  }
  assert.equal(errors.description, undefined);
});

test("lost reports ignore pickup rules and keep Date lost wording", () => {
  assert.deepEqual(validate({ ...valid, shareEmail: false }), {});
  assert.equal(validate({ ...valid, date: "" }).date, "Date lost is required.");
});

test("ReportPage submits found reports and no longer shows the placeholder", async () => {
  const source = await readFile(new URL("../../src/pages/ReportPage.jsx", import.meta.url), "utf8");
  assert.match(source, /createFoundReport\(/);
  assert.doesNotMatch(source, /coming soon/i);
});
