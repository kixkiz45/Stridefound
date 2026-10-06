package edu.pace.laf.matching;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns a {@link ScoreBreakdown} into the short reason shown beside each suggestion,
 * e.g. "Same category, color and location. Similar description, 1 day apart."
 *
 * <p>Factors that earned full points are listed first as "Same ...". Factors that earned
 * some but not all points follow as partial similarities. Factors that earned nothing
 * are left out, so the reason only ever states real similarities.</p>
 */
public class MatchReasonBuilder {

    /** Description overlap at or above this share of its weight counts as "similar". */
    private static final double STRONG_DESCRIPTION_SHARE = 0.5;

    private final MatchingProperties properties;

    public MatchReasonBuilder(MatchingProperties properties) {
        this.properties = properties;
    }

    public String build(ScoreBreakdown b) {
        List<String> same = new ArrayList<>();
        List<String> partly = new ArrayList<>();

        if (b.category() > 0 && b.category() >= properties.categoryWeight()) {
            same.add("category");
        }
        if (b.color() > 0) {
            if (b.color() >= properties.colorWeight()) {
                same.add("color");
            } else {
                partly.add("shares a color");
            }
        }
        if (b.date() > 0) {
            if (b.date() >= properties.dateWeight()) {
                same.add("date");
            } else if (b.dayGap() != null) {
                int gap = Math.abs(b.dayGap());
                partly.add(gap + (gap == 1 ? " day apart" : " days apart"));
            }
        }
        if (b.location() > 0) {
            if (b.location() >= properties.locationWeight()) {
                same.add("location");
            } else {
                partly.add("same campus");
            }
        }
        if (b.description() > 0) {
            boolean strong = b.description() >= STRONG_DESCRIPTION_SHARE * properties.descriptionWeight();
            partly.add(0, strong ? "similar description" : "some words in common");
        }

        List<String> sentences = new ArrayList<>();
        if (!same.isEmpty()) {
            sentences.add("Same " + joinWithAnd(same) + ".");
        }
        if (!partly.isEmpty()) {
            sentences.add(capitalize(String.join(", ", partly)) + ".");
        }
        return sentences.isEmpty() ? "Few details in common." : String.join(" ", sentences);
    }

    static String joinWithAnd(List<String> parts) {
        if (parts.size() == 1) {
            return parts.get(0);
        }
        return String.join(", ", parts.subList(0, parts.size() - 1)) + " and " + parts.get(parts.size() - 1);
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
