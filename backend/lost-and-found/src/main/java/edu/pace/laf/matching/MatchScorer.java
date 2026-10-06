package edu.pace.laf.matching;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Objects;

/**
 * Scores how similar one lost report and one found report are, out of 100.
 *
 * <h2>Per-factor rules (draft, for team confirmation)</h2>
 * <ul>
 *   <li><b>Category</b> - full points when the categories are the same (ignoring case), else 0.</li>
 *   <li><b>Description</b> - item name + description compared by word overlap
 *       ({@link TextSimilarity}); points scale with the overlap.</li>
 *   <li><b>Color</b> - full points for the same color; half points when multi-color
 *       entries share a color (e.g. "Black/Red" vs "Black"); else 0.</li>
 *   <li><b>Date</b> - by the gap between date lost and date found: same day full points,
 *       1 day 80%, 2-3 days 60%, 4-7 days 33%, more than a week 0. An item cannot be found
 *       before it was lost, so a found date more than one day earlier than the lost date
 *       scores 0 (one day of slack allows for mistyped dates).</li>
 *   <li><b>Location</b> - full points for the same place on the same campus; one third for
 *       the same campus but a different place; 0 for different campuses.</li>
 * </ul>
 * The order the two reports are passed in does not matter: matching works both ways.
 */
public class MatchScorer {

    private final MatchingProperties properties;

    public MatchScorer(MatchingProperties properties) {
        this.properties = Objects.requireNonNull(properties);
    }

    public ScoreBreakdown score(MatchableReport first, MatchableReport second) {
        MatchableReport lost = first.side() == ReportSide.LOST ? first : second;
        MatchableReport found = lost == first ? second : first;

        Integer dayGap = dayGap(lost.date(), found.date());
        return new ScoreBreakdown(
                categoryPoints(first.category(), second.category()),
                descriptionPoints(first, second),
                colorPoints(first.color(), second.color()),
                datePoints(dayGap),
                locationPoints(first, second),
                dayGap);
    }

    int categoryPoints(String a, String b) {
        return sameText(a, b) ? properties.categoryWeight() : 0;
    }

    int descriptionPoints(MatchableReport a, MatchableReport b) {
        double similarity = TextSimilarity.similarity(fullText(a), fullText(b));
        return (int) Math.round(similarity * properties.descriptionWeight());
    }

    int colorPoints(String a, String b) {
        if (sameText(a, b)) {
            return properties.colorWeight();
        }
        var colorsA = TextSimilarity.words(a);
        var colorsB = TextSimilarity.words(b);
        colorsA.retainAll(colorsB);
        return colorsA.isEmpty() ? 0 : (int) Math.round(properties.colorWeight() / 2.0);
    }

    int datePoints(Integer dayGap) {
        if (dayGap == null || dayGap < -1) {
            return 0;
        }
        int gap = Math.abs(dayGap);
        double share;
        if (gap == 0) {
            share = 1.0;
        } else if (gap == 1) {
            share = 0.8;
        } else if (gap <= 3) {
            share = 0.6;
        } else if (gap <= 7) {
            share = 1.0 / 3.0;
        } else {
            share = 0.0;
        }
        return (int) Math.round(share * properties.dateWeight());
    }

    int locationPoints(MatchableReport a, MatchableReport b) {
        boolean campusKnown = hasText(a.campus()) && hasText(b.campus());
        if (campusKnown && !sameText(a.campus(), b.campus())) {
            return 0;
        }
        if (sameText(a.place(), b.place())) {
            return properties.locationWeight();
        }
        return campusKnown ? (int) Math.round(properties.locationWeight() / 3.0) : 0;
    }

    static Integer dayGap(LocalDate lostDate, LocalDate foundDate) {
        if (lostDate == null || foundDate == null) {
            return null;
        }
        return (int) ChronoUnit.DAYS.between(lostDate, foundDate);
    }

    private static String fullText(MatchableReport report) {
        String name = report.itemName() == null ? "" : report.itemName();
        String description = report.description() == null ? "" : report.description();
        return name + " " + description;
    }

    private static boolean sameText(String a, String b) {
        return hasText(a) && hasText(b) && normalize(a).equals(normalize(b));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String normalize(String value) {
        return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
