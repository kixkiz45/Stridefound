package edu.pace.laf.reportdetails;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.exceptions.UserNotFoundException;
import edu.pace.laf.matching.ReportSide;
import edu.pace.laf.repositories.ReportRepository;
import edu.pace.laf.repositories.UserRepository;

// Test the service rules without starting the website or changing a real database.
@ExtendWith(MockitoExtension.class)
class ReportDetailsServiceTest {
    @Mock private ReportRepository reports;
    @Mock private UserRepository users;
    private ReportDetailsService service;
    private User owner;
    private User other;
    private Report report;

    @BeforeEach void setup() {
        service = new ReportDetailsService(reports, users);
        owner = User.builder().id(1L).email("owner@pace.edu").userType(UserType.STUDENT).build();
        other = User.builder().id(2L).email("other@pace.edu").userType(UserType.FACULTY).build();
        report = Report.builder().id(7L).owner(owner).side(ReportSide.FOUND).status(ReportStatus.ACTIVE)
                .itemName("Black wallet").category("Wallet").color("Black").description("Small wallet")
                .eventDate(LocalDate.of(2026, 9, 1)).campus("NYC").place("Library")
                .pickupInstructions("Contact the finder at the arranged time.").shareEmail(false).build();
    }

    @Test void signedOutAndDeletedAccountsCannotReadOrResolve() {
        assertThatThrownBy(() -> service.getDetails(null, 7L)).isInstanceOf(UserNotFoundException.class);
        assertThatThrownBy(() -> service.resolve(" ", 7L)).isInstanceOf(UserNotFoundException.class);
        when(users.findByEmail("missing@pace.edu")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.resolve("missing@pace.edu", 7L)).isInstanceOf(UserNotFoundException.class);
        verify(reports, never()).saveAndFlush(any());
    }

    @Test void invalidIdsAreRejectedBeforeLoadingReports() {
        for (Long id : new Long[]{null, 0L, -1L}) {
            assertThatThrownBy(() -> service.getDetails("owner@pace.edu", id))
                    .isInstanceOf(ReportDetailsException.class);
            assertThatThrownBy(() -> service.resolve("owner@pace.edu", id))
                    .isInstanceOf(ReportDetailsException.class);
        }
        verify(reports, never()).findById(any());
        verify(reports, never()).findForChange(any());
    }

    @Test void readingDetailsDoesNotChangeTheReport() {
        when(users.findByEmail(other.getEmail())).thenReturn(Optional.of(other));
        when(reports.findById(7L)).thenReturn(Optional.of(report));
        ReportDetailsResponse result = service.getDetails(other.getEmail(), 7L);
        assertThat(result.contactEmail()).isNull();
        assertThat(result.pickupInstructions()).isEqualTo(report.getPickupInstructions());
        assertThat(result.isOwner()).isFalse();
        assertThat(result.canResolve()).isFalse();
        verify(reports, never()).saveAndFlush(any());
    }

    @Test void resolveUsesTheLockAndSavesTheStatusAndDateTogether() {
        when(users.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        when(reports.findForChange(7L)).thenReturn(Optional.of(report));
        ReportDetailsResponse result = service.resolve(owner.getEmail(), 7L);
        verify(reports).findForChange(7L);
        verify(reports).saveAndFlush(report);
        assertThat(result.status()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(result.resolvedAt()).isNotNull();
        assertThat(result.resolvedAt().getNano() % 1000).isZero();
        assertThat(result.canResolve()).isFalse();
        assertThat(result.contactEmail()).isNull();
        assertThat(result.pickupInstructions()).isNull();
    }

    @Test void anotherUsersRequestCannotSaveAnything() {
        when(users.findByEmail(other.getEmail())).thenReturn(Optional.of(other));
        when(reports.findForChange(7L)).thenReturn(Optional.of(report));
        assertThatThrownBy(() -> service.resolve(other.getEmail(), 7L))
                .isInstanceOfSatisfying(ReportDetailsException.class, e -> assertThat(e.getStatus()).isEqualTo(403));
        assertThat(report.getStatus()).isEqualTo(ReportStatus.ACTIVE);
        assertThat(report.getResolvedAt()).isNull();
        verify(reports, never()).saveAndFlush(any());
    }

    @Test void retryDoesNotChangeTheFirstResolvedDate() {
        Instant first = Instant.parse("2026-09-01T12:30:00Z");
        report.setStatus(ReportStatus.RESOLVED);
        report.setResolvedAt(first);
        when(users.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        when(reports.findForChange(7L)).thenReturn(Optional.of(report));
        assertThat(service.resolve(owner.getEmail(), 7L).resolvedAt()).isEqualTo(first);
        verify(reports, never()).saveAndFlush(any());
    }

    @Test void closedReportsArePrivateToTheirAuthor() {
        report.setStatus(ReportStatus.WITHDRAWN);
        when(users.findByEmail(other.getEmail())).thenReturn(Optional.of(other));
        when(reports.findById(7L)).thenReturn(Optional.of(report));
        assertThatThrownBy(() -> service.getDetails(other.getEmail(), 7L))
                .isInstanceOfSatisfying(ReportDetailsException.class, e -> assertThat(e.getStatus()).isEqualTo(404));
    }

    @Test void missingReportIs404ForReadAndResolve() {
        when(users.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        when(reports.findById(7L)).thenReturn(Optional.empty());
        when(reports.findForChange(7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getDetails(owner.getEmail(), 7L))
                .isInstanceOfSatisfying(ReportDetailsException.class, e -> assertThat(e.getStatus()).isEqualTo(404));
        assertThatThrownBy(() -> service.resolve(owner.getEmail(), 7L))
                .isInstanceOfSatisfying(ReportDetailsException.class, e -> assertThat(e.getStatus()).isEqualTo(404));
    }
}
