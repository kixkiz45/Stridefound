package edu.pace.laf.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

@ExtendWith(MockitoExtension.class)
class AdminReportServiceTest {
    private static final String ADMIN = "admin@pace.edu";

    @Mock private ReportRepository reports;
    @Mock private UserRepository users;
    private AdminReportService service;
    private User admin;
    private User owner;

    @BeforeEach
    void setUp() {
        service = new AdminReportService(reports, users);
        admin = User.builder().id(1L).name("Test Admin").email(ADMIN).passwordHash("x").userType(UserType.ADMIN).build();
        owner = User.builder().id(2L).name("Test Owner").email("owner@pace.edu").passwordHash("x")
                .userType(UserType.STUDENT).build();
    }

    private Report report(ReportStatus status) {
        return Report.builder().id(10L).side(ReportSide.LOST).status(status).itemName("Black wallet")
                .category("Wallet").color("Black").description("Leather").eventDate(LocalDate.now().minusDays(1))
                .campus("NYC").place("Library").owner(owner).build();
    }

    @Test
    void removeSavesReasonAdminAndTime() {
        Report report = report(ReportStatus.ACTIVE);
        when(users.findByEmail(ADMIN)).thenReturn(Optional.of(admin));
        when(reports.findForChange(10L)).thenReturn(Optional.of(report));
        when(reports.saveAndFlush(report)).thenReturn(report);

        AdminReportResponse result = service.remove(ADMIN, 10L, "  Fake report  ");

        assertThat(result.status()).isEqualTo(ReportStatus.REMOVED);
        assertThat(report.getRemovalReason()).isEqualTo("Fake report");
        assertThat(report.getRemovedBy()).isSameAs(admin);
        assertThat(report.getRemovedAt()).isNotNull();
        assertThat(result.removedByName()).isEqualTo("Test Admin");
    }

    @Test
    void blankOrMissingReasonIsRejectedBeforeAnyChange() {
        when(users.findByEmail(ADMIN)).thenReturn(Optional.of(admin));
        for (String reason : new String[] { null, "", "   " }) {
            assertThatThrownBy(() -> service.remove(ADMIN, 10L, reason))
                    .isInstanceOfSatisfying(AdminException.class, e -> assertThat(e.getStatus()).isEqualTo(400));
        }
        verify(reports, never()).findForChange(any());
    }

    @Test
    void tooLongReasonIsRejected() {
        when(users.findByEmail(ADMIN)).thenReturn(Optional.of(admin));
        assertThatThrownBy(() -> service.remove(ADMIN, 10L, "x".repeat(501)))
                .isInstanceOfSatisfying(AdminException.class, e -> assertThat(e.getStatus()).isEqualTo(400));
    }

    @Test
    void onlyActiveReportsCanBeRemoved() {
        when(users.findByEmail(ADMIN)).thenReturn(Optional.of(admin));
        for (ReportStatus status : new ReportStatus[] { ReportStatus.RESOLVED, ReportStatus.WITHDRAWN, ReportStatus.REMOVED }) {
            Report report = report(status);
            when(reports.findForChange(10L)).thenReturn(Optional.of(report));
            assertThatThrownBy(() -> service.remove(ADMIN, 10L, "Duplicate"))
                    .isInstanceOfSatisfying(AdminException.class, e -> assertThat(e.getStatus()).isEqualTo(409));
            assertThat(report.getStatus()).isEqualTo(status);
            assertThat(report.getRemovalReason()).isNull();
        }
        verify(reports, never()).saveAndFlush(any());
    }

    @Test
    void unknownReportGives404() {
        when(users.findByEmail(ADMIN)).thenReturn(Optional.of(admin));
        when(reports.findForChange(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.remove(ADMIN, 99L, "Fake"))
                .isInstanceOfSatisfying(AdminException.class, e -> assertThat(e.getStatus()).isEqualTo(404));
        assertThatThrownBy(() -> service.get(ADMIN, 99L))
                .isInstanceOfSatisfying(AdminException.class, e -> assertThat(e.getStatus()).isEqualTo(404));
    }

    @Test
    void nonAdminIsRejectedEverywhere() {
        when(users.findByEmail("owner@pace.edu")).thenReturn(Optional.of(owner));
        assertThatThrownBy(() -> service.remove("owner@pace.edu", 10L, "Fake"))
                .isInstanceOfSatisfying(AdminException.class, e -> assertThat(e.getStatus()).isEqualTo(403));
        assertThatThrownBy(() -> service.list("owner@pace.edu", null, null))
                .isInstanceOfSatisfying(AdminException.class, e -> assertThat(e.getStatus()).isEqualTo(403));
        assertThatThrownBy(() -> service.get("owner@pace.edu", 10L))
                .isInstanceOfSatisfying(AdminException.class, e -> assertThat(e.getStatus()).isEqualTo(403));
        verify(reports, never()).findForChange(any());
    }

    @Test
    void unknownSessionUserGives401Exception() {
        when(users.findByEmail("ghost@pace.edu")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.remove("ghost@pace.edu", 10L, "Fake"))
                .isInstanceOf(UserNotFoundException.class);
        assertThatThrownBy(() -> service.remove(null, 10L, "Fake")).isInstanceOf(UserNotFoundException.class);
    }
}
