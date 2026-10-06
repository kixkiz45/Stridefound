package edu.pace.laf.matching;

import static edu.pace.laf.matching.MatchingTestData.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MatchScorerTest {

    private final MatchScorer scorer = new MatchScorer(MatchingProperties.defaults());

    private static MatchableReport lost(String category, String color, LocalDate date, String campus, String place) {
        return new MatchableReport(1L, STUDENT, ReportSide.LOST, true, "Item", category, color, "", date, campus, place);
    }

    private static MatchableReport found(String category, String color, LocalDate date, String campus, String place) {
        return new MatchableReport(2L, FACULTY, ReportSide.FOUND, true, "Item", category, color, "", date, campus, place);
    }

    @Test
    void walletStoryWorkedExample() {
        ScoreBreakdown b = scorer.score(lostWallet(), foundWalletLibrary());
        assertEquals(30, b.category());
        assertEquals(14, b.description()); // 3 shared of 6 + 5 words -> 6/11 of 25
        assertEquals(15, b.color());
        assertEquals(12, b.date());        // found 1 day later
        assertEquals(15, b.location());
        assertEquals(86, b.total());
    }

    @Test
    void identicalReportsScoreExactly100() {
        MatchableReport l = new MatchableReport(1L, STUDENT, ReportSide.LOST, true,
                "Blue umbrella", "Umbrella", "Blue", "Folding umbrella", SEP_10, "NYC", "Library");
        MatchableReport f = new MatchableReport(2L, FACULTY, ReportSide.FOUND, true,
                "Blue umbrella", "Umbrella", "Blue", "Folding umbrella", SEP_10, "NYC", "Library");
        assertEquals(100, scorer.score(l, f).total());
    }

    @Test
    void scoreIsTheSameInEitherDirection() {
        assertEquals(scorer.score(lostWallet(), foundWalletStudentCenter()),
                scorer.score(foundWalletStudentCenter(), lostWallet()));
    }

    @Test
    void categoryAndColorIgnoreCaseAndExtraSpaces() {
        ScoreBreakdown b = scorer.score(
                lost("wallet", "BLACK", SEP_10, "NYC", "Library"),
                found("  Wallet ", "black", SEP_10, "NYC", "Library"));
        assertEquals(30, b.category());
        assertEquals(15, b.color());
    }

    @Test
    void differentCategoryAndColorScoreZero() {
        ScoreBreakdown b = scorer.score(
                lost("Wallet", "Black", SEP_10, "NYC", "Library"),
                found("Keys", "Silver", SEP_10, "NYC", "Library"));
        assertEquals(0, b.category());
        assertEquals(0, b.color());
    }

    @Test
    void sharedColorInMultiColorEntryEarnsHalfColorPoints() {
        ScoreBreakdown b = scorer.score(
                lost("Bag", "Black/Red", SEP_10, "NYC", "Library"),
                found("Bag", "Black", SEP_10, "NYC", "Library"));
        assertEquals(8, b.color());
    }

    @ParameterizedTest(name = "found {0} day(s) after lost -> {1} date points")
    @CsvSource({ "0,15", "1,12", "2,9", "3,9", "4,5", "7,5", "8,0", "30,0", "-1,12", "-2,0", "-10,0" })
    void datePointsDependOnTheGap(int daysAfter, int expectedPoints) {
        ScoreBreakdown b = scorer.score(
                lost("Bag", "Red", SEP_10, "NYC", "Library"),
                found("Bag", "Red", SEP_10.plusDays(daysAfter), "NYC", "Library"));
        assertEquals(expectedPoints, b.date());
        assertEquals(daysAfter, b.dayGap());
    }

    @Test
    void locationRules() {
        MatchableReport l = lost("Bag", "Red", SEP_10, "NYC", "Library");
        assertEquals(15, scorer.score(l, found("Bag", "Red", SEP_10, "nyc", "library")).location());
        assertEquals(5, scorer.score(l, found("Bag", "Red", SEP_10, "NYC", "One Pace Plaza")).location());
        assertEquals(0, scorer.score(l, found("Bag", "Red", SEP_10, "Westchester", "Library")).location());
    }

    @Test
    void missingValuesEarnNothingInsteadOfFailing() {
        MatchableReport empty = new MatchableReport(9L, OTHER, ReportSide.FOUND, true,
                null, null, null, null, null, null, null);
        ScoreBreakdown b = scorer.score(lostWallet(), empty);
        assertEquals(0, b.total());
        assertEquals(null, b.dayGap());
    }

    @Test
    void scoreNeverExceeds100WithCustomWeights() {
        MatchScorer custom = new MatchScorer(new MatchingProperties(40, 20, 10, 15, 15, 30, 5));
        MatchableReport l = new MatchableReport(1L, STUDENT, ReportSide.LOST, true,
                "Red bag", "Bag", "Red", "Red bag", SEP_10, "NYC", "Library");
        MatchableReport f = new MatchableReport(2L, FACULTY, ReportSide.FOUND, true,
                "Red bag", "Bag", "Red", "Red bag", SEP_10, "NYC", "Library");
        int total = custom.score(l, f).total();
        assertEquals(100, total);
        assertTrue(custom.score(lostWallet(), foundWaterBottle()).total() <= 100);
    }
}
