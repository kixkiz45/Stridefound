package edu.pace.laf.matching;

import static edu.pace.laf.matching.MatchingTestData.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.util.Locale;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.pace.laf.entities.User;
import edu.pace.laf.matching.dto.MatchResultResponse;
import edu.pace.laf.matching.dto.PossibleMatchesResponse;
import edu.pace.laf.matching.exceptions.NotReportOwnerException;
import edu.pace.laf.matching.exceptions.NotSignedInException;
import edu.pace.laf.repositories.UserRepository;

/** Endpoint behaviour without starting Spring: signed-in user, ownership and response shape. */
class MatchControllerTest {

    private static final String STUDENT_EMAIL = "student@pace.edu";
    private static final String FACULTY_EMAIL = "faculty@pace.edu";

    private MatchController controller;

    @BeforeEach
    void setUp() {
        UserRepository users = mock(UserRepository.class);
        when(users.findByEmail(STUDENT_EMAIL)).thenReturn(Optional.of(User.builder().id(STUDENT).build()));
        when(users.findByEmail(FACULTY_EMAIL)).thenReturn(Optional.of(User.builder().id(FACULTY).build()));
        when(users.findByEmail("nobody@pace.edu")).thenReturn(Optional.empty());

        MatchService service = new MatchService(
                new InMemoryMatchCandidateSource(walletStory()), MatchingProperties.defaults());
        controller = new MatchController(service, new CurrentUserResolver(users));
    }

    private static Principal signedInAs(String email) {
        return () -> email;
    }

    @Test
    void returnsRankedMatchesForTheSignedInOwner() {
        PossibleMatchesResponse response = controller.possibleMatches(LOST_WALLET, signedInAs(STUDENT_EMAIL));

        assertEquals(LOST_WALLET, response.reportId());
        assertEquals("LOST", response.type());
        assertEquals(30, response.minimumScore());
        assertEquals(5, response.maxResults());
        assertEquals(3, response.matches().size());

        MatchResultResponse best = response.matches().get(0);
        assertEquals(FOUND_WALLET_LIBRARY, best.reportId());
        assertEquals("FOUND", best.type());
        assertEquals(86, best.score());
        assertEquals(86, best.breakdown().category() + best.breakdown().description() + best.breakdown().color()
                + best.breakdown().date() + best.breakdown().location());
    }

    @Test
    void worksFromAFoundReportToo() {
        PossibleMatchesResponse response = controller.possibleMatches(FOUND_WALLET_LIBRARY, signedInAs(FACULTY_EMAIL));
        assertEquals(LOST_WALLET, response.matches().get(0).reportId());
    }

    @Test
    void requiresASignedInUser() {
        assertThrows(NotSignedInException.class, () -> controller.possibleMatches(LOST_WALLET, null));
        assertThrows(NotSignedInException.class,
                () -> controller.possibleMatches(LOST_WALLET, signedInAs("nobody@pace.edu")));
    }

    @Test
    void refusesSomeoneElsesReport() {
        assertThrows(NotReportOwnerException.class,
                () -> controller.possibleMatches(LOST_WALLET, signedInAs(FACULTY_EMAIL)));
    }

    @Test
    void matchResultsNeverCarryContactDetails() {
        for (var component : MatchResultResponse.class.getRecordComponents()) {
            String name = component.getName().toLowerCase(Locale.ROOT);
            assertFalse(name.contains("email") || name.contains("pickup") || name.contains("contact")
                    || name.contains("phone") || name.contains("owner"),
                    "Match results must not expose " + component.getName());
        }
    }
}
