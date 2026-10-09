package edu.pace.laf.matching;

import static edu.pace.laf.matching.MatchingTestData.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.pace.laf.matching.exceptions.MatchSourceNotFoundException;
import edu.pace.laf.matching.exceptions.MatchingUnavailableException;
import edu.pace.laf.matching.exceptions.NotReportOwnerException;
import edu.pace.laf.matching.exceptions.ReportNotActiveException;

class MatchServiceTest {

    private InMemoryMatchCandidateSource source;
    private MatchService service;

    @BeforeEach
    void setUp() {
        source = new InMemoryMatchCandidateSource(walletStory());
        service = new MatchService(source, MatchingProperties.defaults());
    }

    private static List<Long> ids(List<ScoredMatch> matches) {
        return matches.stream().map(m -> m.candidate().id()).toList();
    }

    @Test
    void lostReportGetsRankedFoundReports() {
        List<ScoredMatch> matches = service.findMatches(LOST_WALLET, STUDENT);
        assertEquals(List.of(FOUND_WALLET_LIBRARY, FOUND_WALLET_STUDENT_CENTER, FOUND_WATER_BOTTLE), ids(matches));
        assertEquals(List.of(86, 64, 30), matches.stream().map(ScoredMatch::score).toList());
        assertEquals("Same category, color and location. Similar description, 1 day apart.",
                matches.get(0).reason());
    }

    @Test
    void foundReportGetsLostReports_otherDirection() {
        List<ScoredMatch> matches = service.findMatches(FOUND_WALLET_LIBRARY, FACULTY);
        assertEquals(List.of(LOST_WALLET), ids(matches));
        assertEquals(86, matches.get(0).score());
    }

    @Test
    void onlyOppositeSideIsSuggested() {
        service.findMatches(LOST_WALLET, STUDENT)
                .forEach(m -> assertEquals(ReportSide.FOUND, m.candidate().side()));
        service.findMatches(FOUND_KEYS_WESTCHESTER, ANOTHER)
                .forEach(m -> assertEquals(ReportSide.LOST, m.candidate().side()));
    }

    @Test
    void ownReportsAreNeverSuggested() {
        assertFalse(ids(service.findMatches(LOST_WALLET, STUDENT)).contains(FOUND_WALLET_BY_STUDENT));
    }

    @Test
    void closedReportsAreNeverSuggested() {
        assertFalse(ids(service.findMatches(LOST_WALLET, STUDENT)).contains(FOUND_WALLET_RESOLVED));
    }

    @Test
    void reportsBelowTheMinimumAreLeftOut() {
        assertFalse(ids(service.findMatches(LOST_WALLET, STUDENT)).contains(FOUND_KEYS_WESTCHESTER));
        service.findMatches(LOST_WALLET, STUDENT).forEach(m -> assertTrue(m.score() >= 30));
    }

    @Test
    void minimumScoreIsInclusiveAndConfigurable() {
        // The water bottle scores exactly 30 on same date + same place alone.
        assertTrue(ids(service.findMatches(LOST_WALLET, STUDENT)).contains(FOUND_WATER_BOTTLE));
        MatchService stricter = new MatchService(source, new MatchingProperties(30, 25, 15, 15, 15, 35, 5));
        assertFalse(ids(stricter.findMatches(LOST_WALLET, STUDENT)).contains(FOUND_WATER_BOTTLE));
    }

    @Test
    void atMostFiveResultsHighestFirst() {
        for (long i = 0; i < 8; i++) {
            source.save(new MatchableReport(100 + i, 900 + i, ReportSide.FOUND, true,
                    "Black wallet", "Wallet", "Black", "Wallet",
                    SEP_10.plusDays(i), "NYC", i % 2 == 0 ? "Library" : "Gym"));
        }
        List<ScoredMatch> matches = service.findMatches(LOST_WALLET, STUDENT);
        assertEquals(5, matches.size());
        for (int i = 1; i < matches.size(); i++) {
            assertTrue(matches.get(i - 1).score() >= matches.get(i).score(), "results must be highest first");
        }
    }

    @Test
    void tiesPreferTheCloserDateThenTheNewerReport() {
        MatchableReport a = new MatchableReport(10L, OTHER, ReportSide.FOUND, true, "x", "c", "c", "", SEP_10, null, null);
        MatchableReport b = new MatchableReport(11L, OTHER, ReportSide.FOUND, true, "x", "c", "c", "", SEP_10, null, null);
        ScoredMatch farDate = new ScoredMatch(a, new ScoreBreakdown(30, 0, 15, 0, 0, 9), "");
        ScoredMatch nearDate = new ScoredMatch(b, new ScoreBreakdown(30, 0, 0, 15, 0, 0), "");
        ScoredMatch nearDateOlder = new ScoredMatch(a, new ScoreBreakdown(30, 0, 0, 15, 0, 0), "");
        List<ScoredMatch> list = new ArrayList<>(List.of(farDate, nearDateOlder, nearDate));
        list.sort(MatchService.RANKING);
        assertEquals(List.of(nearDate, nearDateOlder, farDate), list);
    }

    @Test
    void refreshingReflectsNewEditedAndClosedReports() {
        assertEquals(3, service.findMatches(LOST_WALLET, STUDENT).size());

        // A new found report appears on the next request.
        source.save(new MatchableReport(50L, OTHER, ReportSide.FOUND, true, "Black wallet", "Wallet", "Black",
                "Small black leather wallet with zip pocket", SEP_10, "NYC", "Library"));
        assertEquals(50L, service.findMatches(LOST_WALLET, STUDENT).get(0).candidate().id());

        // Resolving it takes it out again.
        source.save(new MatchableReport(50L, OTHER, ReportSide.FOUND, false, "Black wallet", "Wallet", "Black",
                "Small black leather wallet with zip pocket", SEP_10, "NYC", "Library"));
        assertFalse(ids(service.findMatches(LOST_WALLET, STUDENT)).contains(50L));

        // Editing a candidate changes its score.
        MatchableReport edited = new MatchableReport(FOUND_WALLET_STUDENT_CENTER, OTHER, ReportSide.FOUND, true,
                "Wallet", "Wallet", "Brown", "Wallet with a few receipts inside.", SEP_10.plusDays(2), "NYC",
                "Student Center");
        source.save(edited);
        ScoredMatch changed = service.findMatches(LOST_WALLET, STUDENT).stream()
                .filter(m -> m.candidate().id() == FOUND_WALLET_STUDENT_CENTER).findFirst().orElseThrow();
        assertEquals(49, changed.score());
    }

    @Test
    void noQualifyingReportsGivesAnEmptyListNotAnError() {
        source.save(new MatchableReport(60L, STUDENT, ReportSide.LOST, true, "Violin", "Instrument", "Brown",
                "Violin in a hard case", SEP_10.minusDays(40), "Westchester", "Music Room"));
        assertTrue(service.findMatches(60L, STUDENT).isEmpty());
    }

    @Test
    void unknownReportIsNotFound() {
        assertThrows(MatchSourceNotFoundException.class, () -> service.findMatches(999L, STUDENT));
    }

    @Test
    void someoneElsesReportIsForbidden() {
        assertThrows(NotReportOwnerException.class, () -> service.findMatches(LOST_WALLET, FACULTY));
    }

    @Test
    void closedReportCannotBeMatched() {
        assertThrows(ReportNotActiveException.class, () -> service.findMatches(FOUND_WALLET_RESOLVED, OTHER));
    }

    @Test
    void notConnectedSourceReportsUnavailable() {
        MatchService unconnected = new MatchService(new NotConnectedCandidateSource(), MatchingProperties.defaults());
        assertThrows(MatchingUnavailableException.class, () -> unconnected.findMatches(LOST_WALLET, STUDENT));
    }
}
