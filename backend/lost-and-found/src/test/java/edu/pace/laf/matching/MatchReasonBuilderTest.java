package edu.pace.laf.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class MatchReasonBuilderTest {

    private final MatchReasonBuilder builder = new MatchReasonBuilder(MatchingProperties.defaults());

    @Test
    void walletStoryReason() {
        ScoreBreakdown b = new ScoreBreakdown(30, 14, 15, 12, 15, 1);
        assertEquals("Same category, color and location. Similar description, 1 day apart.", builder.build(b));
    }

    @Test
    void partialFactorsAreDescribedHonestly() {
        ScoreBreakdown b = new ScoreBreakdown(30, 5, 15, 9, 5, 2);
        assertEquals("Same category and color. Some words in common, 2 days apart, same campus.", builder.build(b));
    }

    @Test
    void fullDateAndLocationOnly() {
        ScoreBreakdown b = new ScoreBreakdown(0, 0, 0, 15, 15, 0);
        assertEquals("Same date and location.", builder.build(b));
    }

    @Test
    void factorsWithNoPointsAreNeverMentioned() {
        ScoreBreakdown b = new ScoreBreakdown(30, 0, 0, 0, 0, 20);
        assertEquals("Same category.", builder.build(b));
    }

    @Test
    void sharedColorIsPartial() {
        ScoreBreakdown b = new ScoreBreakdown(30, 0, 8, 0, 0, null);
        assertEquals("Same category. Shares a color.", builder.build(b));
    }

    @Test
    void joinsListsInPlainEnglish() {
        assertEquals("a", MatchReasonBuilder.joinWithAnd(List.of("a")));
        assertEquals("a and b", MatchReasonBuilder.joinWithAnd(List.of("a", "b")));
        assertEquals("a, b and c", MatchReasonBuilder.joinWithAnd(List.of("a", "b", "c")));
    }
}
