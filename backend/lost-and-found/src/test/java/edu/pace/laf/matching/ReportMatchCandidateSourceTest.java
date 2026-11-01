package edu.pace.laf.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.repositories.ReportRepository;

/**
 * Tests for ReportMatchCandidateSource (added with Story 3): it copies the right fields from the
 * Report entity and asks the repository only for Active reports on the wanted side from other users.
 */
class ReportMatchCandidateSourceTest {

    private final ReportRepository repository = mock(ReportRepository.class);
    private final ReportMatchCandidateSource source = new ReportMatchCandidateSource(repository);

    private static Report report(long id, long ownerId, ReportSide side, ReportStatus status) {
        return Report.builder()
                .id(id)
                .owner(User.builder().id(ownerId).build())
                .side(side)
                .status(status)
                .itemName("Black wallet")
                .category("Wallet")
                .color("Black")
                .description("Small black leather wallet")
                .eventDate(LocalDate.of(2026, 9, 10))
                .campus("NYC")
                .place("Library")
                .build();
    }

    @Test
    void copiesEveryFieldMatchingNeeds() {
        when(repository.findById(1L)).thenReturn(Optional.of(report(1, 101, ReportSide.LOST, ReportStatus.ACTIVE)));

        MatchableReport m = source.findReport(1L).orElseThrow();

        assertEquals(1L, m.id());
        assertEquals(101L, m.ownerId());
        assertEquals(ReportSide.LOST, m.side());
        assertTrue(m.active());
        assertEquals("Black wallet", m.itemName());
        assertEquals("Wallet", m.category());
        assertEquals("Black", m.color());
        assertEquals("Small black leather wallet", m.description());
        assertEquals(LocalDate.of(2026, 9, 10), m.date());
        assertEquals("NYC", m.campus());
        assertEquals("Library", m.place());
    }

    @Test
    void everyClosedStatusIsInactive() {
        for (ReportStatus closed : List.of(ReportStatus.RESOLVED, ReportStatus.WITHDRAWN, ReportStatus.REMOVED)) {
            when(repository.findById(2L)).thenReturn(Optional.of(report(2, 101, ReportSide.FOUND, closed)));
            assertFalse(source.findReport(2L).orElseThrow().active(), closed + " must not be matched");
        }
    }

    @Test
    void unknownReportIsEmpty() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertTrue(source.findReport(99L).isEmpty());
    }

    @Test
    void asksOnlyForActiveReportsOnTheWantedSideFromOtherUsers() {
        when(repository.findBySideAndStatusAndOwnerIdNot(ReportSide.FOUND, ReportStatus.ACTIVE, 101L))
                .thenReturn(List.of(report(3, 202, ReportSide.FOUND, ReportStatus.ACTIVE)));

        List<MatchableReport> found = source.findActiveCandidates(ReportSide.FOUND, 101L);

        assertEquals(1, found.size());
        assertEquals(3L, found.get(0).id());
        assertEquals(202L, found.get(0).ownerId());
    }
}
