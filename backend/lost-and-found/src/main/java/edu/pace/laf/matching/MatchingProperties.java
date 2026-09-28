package edu.pace.laf.matching;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Tunable matching settings, bound from {@code app.matching.*}.
 *
 * <p>The defaults are the starting weights agreed in the Project Plan
 * (category 30, description 25, color/date/location 15 each; show up to five
 * results scoring at least 30). They can be changed in application.properties
 * without touching code, e.g. {@code app.matching.minimum-score=35}.</p>
 *
 * <p>The five weights must add up to 100 so the score really is "out of 100".</p>
 */
@ConfigurationProperties(prefix = "app.matching")
public record MatchingProperties(
        @DefaultValue("30") int categoryWeight,
        @DefaultValue("25") int descriptionWeight,
        @DefaultValue("15") int colorWeight,
        @DefaultValue("15") int dateWeight,
        @DefaultValue("15") int locationWeight,
        @DefaultValue("30") int minimumScore,
        @DefaultValue("5") int maxResults) {

    public static final int MAX_SCORE = 100;

    public MatchingProperties {
        int[] weights = { categoryWeight, descriptionWeight, colorWeight, dateWeight, locationWeight };
        int sum = 0;
        for (int w : weights) {
            if (w < 0) {
                throw new IllegalArgumentException("Matching weights cannot be negative");
            }
            sum += w;
        }
        if (sum != MAX_SCORE) {
            throw new IllegalArgumentException(
                    "Matching weights must add up to " + MAX_SCORE + " but add up to " + sum);
        }
        if (minimumScore < 0 || minimumScore > MAX_SCORE) {
            throw new IllegalArgumentException("Minimum score must be between 0 and " + MAX_SCORE);
        }
        if (maxResults < 1) {
            throw new IllegalArgumentException("Max results must be at least 1");
        }
    }

    /** The Project Plan starting settings. */
    public static MatchingProperties defaults() {
        return new MatchingProperties(30, 25, 15, 15, 15, 30, 5);
    }
}
