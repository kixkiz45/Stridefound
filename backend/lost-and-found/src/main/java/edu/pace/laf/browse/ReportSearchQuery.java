package edu.pace.laf.browse;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import edu.pace.laf.matching.ReportSide;

/** Clean up and check the filters before searching. */
public record ReportSearchQuery(String q, ReportSide side, String category, String color,
        String campus, String place, LocalDate dateFrom, LocalDate dateTo, int page, int size) {

    public static final int DEFAULT_SIZE = 6;
    public static final int MAX_SIZE = 60;
    public static final int MAX_PAGE = 100_000;

    public static ReportSearchQuery from(Map<String, String> input) {
        Map<String, String> errors = new LinkedHashMap<>();
        String q = text(input, "q", 1000, errors);
        String category = text(input, "category", 255, errors);
        String color = text(input, "color", 255, errors);
        String campus = text(input, "campus", 255, errors);
        String place = text(input, "place", 255, errors);

        // A blank type means both Lost and Found. Other values must be valid.
        ReportSide side = null;
        String sideText = clean(input.get("side"));
        if (!sideText.isEmpty()) {
            try {
                side = ReportSide.valueOf(sideText.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                errors.put("side", "Type must be Lost or Found.");
            }
        }
        LocalDate from = date(input, "dateFrom", errors);
        LocalDate to = date(input, "dateTo", errors);
        // Using the same date for both ends is allowed. A reversed range is not.
        if (from != null && to != null && from.isAfter(to)) {
            errors.put("dateTo", "End date must be on or after the start date.");
        }
        int page = number(input, "page", 0, 0, MAX_PAGE, errors);
        int size = number(input, "size", DEFAULT_SIZE, 1, MAX_SIZE, errors);
        // Return all field errors together instead of making the user fix one at a time.
        if (!errors.isEmpty()) {
            throw new SearchValidationException(errors);
        }
        return new ReportSearchQuery(q, side, category, color, campus, place, from, to, page, size);
    }

    /** Search for %, _ and backslash as typed, not as extra SQL matching rules. */
    public static String literalContainsPattern(String text) {
        return "%" + text.toLowerCase(Locale.ROOT).replace("\\", "\\\\")
                .replace("%", "\\%").replace("_", "\\_") + "%";
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private static String text(Map<String, String> input, String key, int limit, Map<String, String> errors) {
        String value = clean(input.get(key));
        if (value.length() > limit) {
            errors.put(key, "Use no more than " + limit + " characters.");
        }
        return value;
    }

    private static LocalDate date(Map<String, String> input, String key, Map<String, String> errors) {
        String value = clean(input.get(key));
        // Leaving a date blank means there is no limit on that side of the range.
        if (value.isEmpty()) return null;
        try {
            if (!value.matches("\\d{4}-\\d{2}-\\d{2}")) throw new DateTimeParseException("Invalid date", value, 0);
            LocalDate parsed = LocalDate.parse(value);
            if (parsed.getYear() < 1) throw new DateTimeParseException("Invalid year", value, 0);
            return parsed;
        } catch (DateTimeParseException ex) {
            errors.put(key, "Use a valid date in YYYY-MM-DD format.");
            return null;
        }
    }

    private static int number(Map<String, String> input, String key, int fallback, int min, int max,
            Map<String, String> errors) {
        String value = clean(input.get(key));
        if (value.isEmpty()) return fallback;
        try {
            if (!value.matches("\\d+")) throw new NumberFormatException();
            int number = Integer.parseInt(value);
            if (number < min || number > max) throw new NumberFormatException();
            return number;
        } catch (NumberFormatException ex) {
            errors.put(key, "Use a whole number from " + min + " to " + max + ".");
            return fallback;
        }
    }
}
