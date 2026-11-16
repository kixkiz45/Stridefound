package edu.pace.laf.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import edu.pace.laf.dto.CreateFoundReportRequest;
import edu.pace.laf.dto.CreateLostReportRequest;
import edu.pace.laf.dto.ReportResponse;
import edu.pace.laf.dto.UpdateReportRequest;
import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.exceptions.ContactMethodMissingException;
import edu.pace.laf.exceptions.NotReportOwnerException;
import edu.pace.laf.exceptions.ReportNotActiveException;
import edu.pace.laf.exceptions.ReportNotFoundException;
import edu.pace.laf.exceptions.UserNotFoundException;
import edu.pace.laf.matching.ReportSide;
import edu.pace.laf.repositories.ReportRepository;
import edu.pace.laf.repositories.UserRepository;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private ReportRepository reportRepository;

    @Mock
    private UserRepository userRepository;

    private ReportService reportService;

    private User jane;
    private User sam;

    @BeforeEach
    void setUp() {
        reportService = new ReportService(reportRepository, userRepository);
        jane = User.builder().id(1L).name("Jane Student").email("jane@pace.edu")
                .passwordHash("hash").userType(UserType.STUDENT).build();
        sam = User.builder().id(2L).name("Sam Faculty").email("sam@pace.edu")
                .passwordHash("hash").userType(UserType.FACULTY).build();
    }

    private CreateLostReportRequest request() {
        return new CreateLostReportRequest("  Black wallet ", " Wallet", "Black ", " Leather wallet with cards ",
                LocalDate.of(2026, 9, 10), " Pleasantville ", " Library ");
    }

    @Test
    void createLostReportSavesActiveLostReportUnderOwner() {
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.save(any(Report.class))).thenAnswer(inv -> {
            Report r = inv.getArgument(0);
            r.setId(7L);
            return r;
        });

        ReportResponse response = reportService.createLostReport("jane@pace.edu", request());

        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(captor.capture());
        Report saved = captor.getValue();
        assertThat(saved.getSide()).isEqualTo(ReportSide.LOST);
        assertThat(saved.getStatus()).isEqualTo(ReportStatus.ACTIVE);
        assertThat(saved.getOwner()).isSameAs(jane);
        assertThat(saved.getEventDate()).isEqualTo(LocalDate.of(2026, 9, 10));
        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.matchesLink()).isEqualTo("/api/reports/7/matches");
    }

    @Test
    void createLostReportTrimsTextFields() {
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.save(any(Report.class))).thenAnswer(inv -> inv.getArgument(0));

        reportService.createLostReport("jane@pace.edu", request());

        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(captor.capture());
        Report saved = captor.getValue();
        assertThat(saved.getItemName()).isEqualTo("Black wallet");
        assertThat(saved.getCategory()).isEqualTo("Wallet");
        assertThat(saved.getColor()).isEqualTo("Black");
        assertThat(saved.getDescription()).isEqualTo("Leather wallet with cards");
        assertThat(saved.getCampus()).isEqualTo("Pleasantville");
        assertThat(saved.getPlace()).isEqualTo("Library");
    }

    @Test
    void createLostReportWithUnknownUserThrowsAndSavesNothing() {
        when(userRepository.findByEmail("ghost@pace.edu")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.createLostReport("ghost@pace.edu", request()))
                .isInstanceOf(UserNotFoundException.class);
        verify(reportRepository, never()).save(any());
    }

    private CreateFoundReportRequest foundRequest(String pickupInstructions, Boolean shareEmail) {
        return new CreateFoundReportRequest("  Black wallet ", " Wallet", "Black ", " Leather wallet ",
                LocalDate.of(2026, 9, 10), " Pleasantville ", " Library ", pickupInstructions, shareEmail);
    }

    private Report saveFound(CreateFoundReportRequest request) {
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.save(any(Report.class))).thenAnswer(inv -> {
            Report r = inv.getArgument(0);
            r.setId(8L);
            return r;
        });

        reportService.createFoundReport("jane@pace.edu", request);

        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void createFoundReportSavesActiveFoundReportUnderOwner() {
        Report saved = saveFound(foundRequest("  Front desk  ", null));

        assertThat(saved.getSide()).isEqualTo(ReportSide.FOUND);
        assertThat(saved.getStatus()).isEqualTo(ReportStatus.ACTIVE);
        assertThat(saved.getOwner()).isSameAs(jane);
        assertThat(saved.getItemName()).isEqualTo("Black wallet");
        assertThat(saved.getPlace()).isEqualTo("Library");
        assertThat(saved.getPickupInstructions()).isEqualTo("Front desk");
        assertThat(saved.isShareEmail()).isFalse();
    }

    @Test
    void createFoundReportStoresEmailConsentAndNullsBlankPickupInstructions() {
        Report saved = saveFound(foundRequest("   ", true));

        assertThat(saved.getPickupInstructions()).isNull();
        assertThat(saved.isShareEmail()).isTrue();
    }

    @Test
    void createFoundReportReturnsOwnerResponseWithContactFields() {
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.save(any(Report.class))).thenAnswer(inv -> {
            Report r = inv.getArgument(0);
            r.setId(8L);
            return r;
        });

        ReportResponse response = reportService.createFoundReport("jane@pace.edu", foundRequest("Front desk", true));

        assertThat(response.id()).isEqualTo(8L);
        assertThat(response.side()).isEqualTo(ReportSide.FOUND);
        assertThat(response.pickupInstructions()).isEqualTo("Front desk");
        assertThat(response.shareEmail()).isTrue();
        assertThat(response.matchesLink()).isEqualTo("/api/reports/8/matches");
    }

    @Test
    void createFoundReportWithUnknownUserThrowsAndSavesNothing() {
        when(userRepository.findByEmail("ghost@pace.edu")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.createFoundReport("ghost@pace.edu", foundRequest("Front desk", null)))
                .isInstanceOf(UserNotFoundException.class);
        verify(reportRepository, never()).save(any());
    }

    @Test
    void getMyReportsReturnsOwnersReportsInRepositoryOrder() {
        Report newer = Report.builder().id(2L).side(ReportSide.LOST).itemName("Keys").owner(jane).build();
        Report older = Report.builder().id(1L).side(ReportSide.LOST).itemName("Wallet").owner(jane).build();
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.findByOwnerIdOrderByCreatedAtDescIdDesc(1L)).thenReturn(List.of(newer, older));

        List<ReportResponse> reports = reportService.getMyReports("jane@pace.edu");

        assertThat(reports).extracting(ReportResponse::id).containsExactly(2L, 1L);
    }

    @Test
    void getMyReportsWithUnknownUserThrows() {
        when(userRepository.findByEmail("ghost@pace.edu")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.getMyReports("ghost@pace.edu"))
                .isInstanceOf(UserNotFoundException.class);
    }

    private Report activeReport(long id, User owner, ReportSide side) {
        return Report.builder().id(id).owner(owner).side(side).status(ReportStatus.ACTIVE)
                .itemName("Black wallet").category("Wallet").color("Black").description("Leather wallet")
                .eventDate(LocalDate.of(2026, 9, 1)).campus("Pleasantville").place("Library").build();
    }

    private UpdateReportRequest updateRequest(String pickupInstructions, Boolean shareEmail) {
        return new UpdateReportRequest("  Blue backpack ", " Bag", "Blue ", " Backpack with a key ring ",
                LocalDate.of(2026, 9, 10), " NYC ", " Student Center ", pickupInstructions, shareEmail);
    }

    @Test
    void updateReportSavesEditedFieldsOnOwnedActiveLostReport() {
        Report report = activeReport(5L, jane, ReportSide.LOST);
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.findForChange(5L)).thenReturn(Optional.of(report));
        when(reportRepository.save(any(Report.class))).thenAnswer(inv -> inv.getArgument(0));

        ReportResponse response = reportService.updateReport("jane@pace.edu", 5L, updateRequest(null, null));

        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(captor.capture());
        Report saved = captor.getValue();
        assertThat(saved.getItemName()).isEqualTo("Blue backpack");
        assertThat(saved.getCategory()).isEqualTo("Bag");
        assertThat(saved.getColor()).isEqualTo("Blue");
        assertThat(saved.getDescription()).isEqualTo("Backpack with a key ring");
        assertThat(saved.getCampus()).isEqualTo("NYC");
        assertThat(saved.getPlace()).isEqualTo("Student Center");
        assertThat(saved.getSide()).isEqualTo(ReportSide.LOST);
        assertThat(saved.getOwner()).isSameAs(jane);
        assertThat(response.itemName()).isEqualTo("Blue backpack");
    }

    @Test
    void updateReportOnFoundReportWithPickupInstructionsSucceeds() {
        Report report = activeReport(5L, jane, ReportSide.FOUND);
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.findForChange(5L)).thenReturn(Optional.of(report));
        when(reportRepository.save(any(Report.class))).thenAnswer(inv -> inv.getArgument(0));

        reportService.updateReport("jane@pace.edu", 5L, updateRequest("  Front desk  ", null));

        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(captor.capture());
        assertThat(captor.getValue().getPickupInstructions()).isEqualTo("Front desk");
        assertThat(captor.getValue().isShareEmail()).isFalse();
    }

    @Test
    void updateReportOnFoundReportWithEmailConsentOnlySucceeds() {
        Report report = activeReport(5L, jane, ReportSide.FOUND);
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.findForChange(5L)).thenReturn(Optional.of(report));
        when(reportRepository.save(any(Report.class))).thenAnswer(inv -> inv.getArgument(0));

        reportService.updateReport("jane@pace.edu", 5L, updateRequest(null, true));

        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(captor.capture());
        assertThat(captor.getValue().getPickupInstructions()).isNull();
        assertThat(captor.getValue().isShareEmail()).isTrue();
    }

    @Test
    void updateReportOnFoundReportWithoutContactMethodThrowsAndSavesNothing() {
        Report report = activeReport(5L, jane, ReportSide.FOUND);
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.findForChange(5L)).thenReturn(Optional.of(report));

        assertThatThrownBy(() -> reportService.updateReport("jane@pace.edu", 5L, updateRequest("   ", false)))
                .isInstanceOf(ContactMethodMissingException.class);
        verify(reportRepository, never()).save(any());
    }

    @Test
    void updateReportOnLostReportIgnoresContactMethodRule() {
        Report report = activeReport(5L, jane, ReportSide.LOST);
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.findForChange(5L)).thenReturn(Optional.of(report));
        when(reportRepository.save(any(Report.class))).thenAnswer(inv -> inv.getArgument(0));

        reportService.updateReport("jane@pace.edu", 5L, updateRequest(null, null));

        verify(reportRepository).save(any());
    }

    @Test
    void updateReportWithUnknownReportIdThrowsAndSavesNothing() {
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.findForChange(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.updateReport("jane@pace.edu", 99L, updateRequest(null, null)))
                .isInstanceOf(ReportNotFoundException.class);
        verify(reportRepository, never()).save(any());
    }

    @Test
    void updateReportOnAnotherUsersReportThrowsAndSavesNothing() {
        Report report = activeReport(5L, sam, ReportSide.LOST);
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.findForChange(5L)).thenReturn(Optional.of(report));

        assertThatThrownBy(() -> reportService.updateReport("jane@pace.edu", 5L, updateRequest(null, null)))
                .isInstanceOf(NotReportOwnerException.class);
        verify(reportRepository, never()).save(any());
    }

    @Test
    void updateReportOnNonActiveReportThrowsAndSavesNothing() {
        for (ReportStatus closed : List.of(ReportStatus.RESOLVED, ReportStatus.WITHDRAWN, ReportStatus.REMOVED)) {
            Report report = activeReport(5L, jane, ReportSide.LOST);
            report.setStatus(closed);
            when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
            when(reportRepository.findForChange(5L)).thenReturn(Optional.of(report));

            assertThatThrownBy(() -> reportService.updateReport("jane@pace.edu", 5L, updateRequest(null, null)))
                    .isInstanceOf(ReportNotActiveException.class);
        }
        verify(reportRepository, never()).save(any());
    }

    @Test
    void updateReportWithUnknownUserThrowsAndSavesNothing() {
        when(userRepository.findByEmail("ghost@pace.edu")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.updateReport("ghost@pace.edu", 5L, updateRequest(null, null)))
                .isInstanceOf(UserNotFoundException.class);
        verify(reportRepository, never()).save(any());
    }

    @Test
    void withdrawReportSetsStatusToWithdrawn() {
        Report report = activeReport(5L, jane, ReportSide.LOST);
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.findForChange(5L)).thenReturn(Optional.of(report));
        when(reportRepository.save(any(Report.class))).thenAnswer(inv -> inv.getArgument(0));

        ReportResponse response = reportService.withdrawReport("jane@pace.edu", 5L);

        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(ReportStatus.WITHDRAWN);
        assertThat(captor.getValue().getItemName()).isEqualTo("Black wallet");
        assertThat(response.status()).isEqualTo(ReportStatus.WITHDRAWN);
    }

    @Test
    void withdrawReportOnUnknownReportIdThrowsAndSavesNothing() {
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.findForChange(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.withdrawReport("jane@pace.edu", 99L))
                .isInstanceOf(ReportNotFoundException.class);
        verify(reportRepository, never()).save(any());
    }

    @Test
    void withdrawReportOnAnotherUsersReportThrowsAndSavesNothing() {
        Report report = activeReport(5L, sam, ReportSide.LOST);
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
        when(reportRepository.findForChange(5L)).thenReturn(Optional.of(report));

        assertThatThrownBy(() -> reportService.withdrawReport("jane@pace.edu", 5L))
                .isInstanceOf(NotReportOwnerException.class);
        verify(reportRepository, never()).save(any());
    }

    @Test
    void withdrawReportOnNonActiveReportThrowsAndSavesNothing() {
        for (ReportStatus closed : List.of(ReportStatus.RESOLVED, ReportStatus.WITHDRAWN, ReportStatus.REMOVED)) {
            Report report = activeReport(5L, jane, ReportSide.LOST);
            report.setStatus(closed);
            when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(jane));
            when(reportRepository.findForChange(5L)).thenReturn(Optional.of(report));

            assertThatThrownBy(() -> reportService.withdrawReport("jane@pace.edu", 5L))
                    .isInstanceOf(ReportNotActiveException.class);
        }
        verify(reportRepository, never()).save(any());
    }

    @Test
    void withdrawReportWithUnknownUserThrowsAndSavesNothing() {
        when(userRepository.findByEmail("ghost@pace.edu")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.withdrawReport("ghost@pace.edu", 5L))
                .isInstanceOf(UserNotFoundException.class);
        verify(reportRepository, never()).save(any());
    }
}
