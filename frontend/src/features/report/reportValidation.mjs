import {
  MAX_DESCRIPTION,
  MAX_PICKUP_INSTRUCTIONS,
  MAX_SHORT_TEXT,
} from "../../constants/reportOptions.js";

// Local date as yyyy-MM-dd. Not toISOString(), which uses UTC and can be a day off.
export function todayLocal() {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return `${now.getFullYear()}-${month}-${day}`;
}

/*
 * Mirrors the rules in the backend's CreateLostReportRequest and
 * CreateFoundReportRequest (required fields, @PastOrPresent date, length limits,
 * and for found reports: pickup instructions or shared email). Keep them in sync;
 * the backend is the authority and its fieldErrors are shown if they disagree.
 * The found contact rule uses the backend's key, contactMethodProvided.
 */
export function validate(
  {
    itemName,
    category,
    color,
    date,
    campus,
    place,
    description,
    pickupInstructions = "",
    shareEmail = false,
  },
  isFound = false,
) {
  const dateLabel = isFound ? "Date found" : "Date lost";
  const errors = {};
  if (!itemName.trim()) {
    errors.itemName = "Item name is required.";
  } else if (itemName.trim().length > MAX_SHORT_TEXT) {
    errors.itemName = `Item name must be at most ${MAX_SHORT_TEXT} characters.`;
  }
  if (!category) errors.category = "Category is required.";
  if (!color) errors.color = "Color is required.";
  if (!date) {
    errors.date = `${dateLabel} is required.`;
  } else if (date > todayLocal()) {
    errors.date = `${dateLabel} must not be in the future.`;
  }
  if (!campus) errors.campus = "Campus is required.";
  if (!place) errors.place = "Location is required.";
  if (description.trim().length > MAX_DESCRIPTION) {
    errors.description = `Description must be at most ${MAX_DESCRIPTION} characters.`;
  }
  if (isFound) {
    const pickup = pickupInstructions.trim();
    if (pickup.length > MAX_PICKUP_INSTRUCTIONS) {
      errors.pickupInstructions = `Pickup instructions must be at most ${MAX_PICKUP_INSTRUCTIONS} characters.`;
    } else if (!pickup && !shareEmail) {
      errors.contactMethodProvided =
        "Provide pickup instructions or agree to share your university email.";
    }
  }
  return errors;
}
