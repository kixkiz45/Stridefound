/*
 * The only definition of valid report values: the backend accepts any text for
 * category, color, campus and place. Matching compares category and campus
 * case-insensitively and color by word overlap, so renaming or removing a value
 * can break matching against reports that already use it.
 */
export const CATEGORIES = [
  "Wallet",
  "Phone",
  "Keys",
  "Bag",
  "Clothing",
  "Electronics",
  "ID / Card",
  "Books",
  "Other",
];

export const COLORS = [
  "Black",
  "White",
  "Gray",
  "Brown",
  "Red",
  "Orange",
  "Yellow",
  "Green",
  "Blue",
  "Purple",
  "Pink",
  "Multicolor",
];

// Campus -> places on that campus. Campus names match the backend's examples.
export const CAMPUS_PLACES = {
  NYC: ["Library", "Student Center", "Classroom Building", "Cafeteria", "Gym", "Other"],
  Westchester: ["Library", "Student Center", "Classroom Building", "Cafeteria", "Gym", "Other"],
};

// Length limits from the backend's report request DTOs (@Size).
export const MAX_SHORT_TEXT = 255;
export const MAX_DESCRIPTION = 1000;
export const MAX_PICKUP_INSTRUCTIONS = 500;
