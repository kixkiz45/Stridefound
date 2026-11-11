package edu.pace.laf.repositories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.matching.ReportSide;

@DataJpaTest
class ReportRepositoryTest {

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private UserRepository userRepository;

    private User jane;
    private User sam;

    @BeforeEach
    void setUp() {
        jane = userRepository.save(newUser("Jane Student", "jane@pace.edu"));
        sam = userRepository.save(newUser("Sam Faculty", "sam@pace.edu"));
    }

    private User newUser(String name, String email) {
        return User.builder().name(name).email(email).passwordHash("hashed-password")
                .userType(UserType.STUDENT).build();
    }

    private Report newReport(User owner, String itemName) {
        return Report.builder()
                .side(ReportSide.LOST)
                .itemName(itemName)
                .category("Wallet")
                .color("Black")
                .description("Leather wallet with cards")
                .eventDate(LocalDate.of(2026, 9, 10))
                .campus("Pleasantville")
                .place("Library")
                .owner(owner)
                .build();
    }

    @Test
    void savingReportPersistsItWithActiveStatusAndTimestamps() {
        Report saved = reportRepository.saveAndFlush(newReport(jane, "Wallet"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(ReportStatus.ACTIVE);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void findByOwnerReturnsOnlyThatUsersReportsNewestFirst() {
        Report first = reportRepository.saveAndFlush(newReport(jane, "Wallet"));
        Report second = reportRepository.saveAndFlush(newReport(jane, "Keys"));
        reportRepository.saveAndFlush(newReport(sam, "Water bottle"));

        List<Report> reports = reportRepository.findByOwnerIdOrderByCreatedAtDescIdDesc(jane.getId());

        assertThat(reports).extracting(Report::getId).containsExactly(second.getId(), first.getId());
    }

    @Test
    void findByOwnerWithNoReportsReturnsEmptyList() {
        assertThat(reportRepository.findByOwnerIdOrderByCreatedAtDescIdDesc(jane.getId())).isEmpty();
    }

    @Test
    void lostReportDefaultsToNoPickupInstructionsAndNoEmailSharing() {
        Report saved = reportRepository.saveAndFlush(newReport(jane, "Wallet"));

        assertThat(saved.getPickupInstructions()).isNull();
        assertThat(saved.isShareEmail()).isFalse();
    }

    @Test
    void foundReportPersistsPickupInstructionsAndEmailConsent() {
        Report found = newReport(jane, "Wallet");
        found.setPickupInstructions("Front desk");
        found.setShareEmail(true);
        Report saved = reportRepository.saveAndFlush(found);
        reportRepository.flush();

        Report reloaded = reportRepository.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getPickupInstructions()).isEqualTo("Front desk");
        assertThat(reloaded.isShareEmail()).isTrue();
    }

    @Test
    void findCandidatesReturnsOnlyActiveReportsOnTheSideFromOtherOwners() {
        Report foundBySam = newReport(sam, "Wallet");
        foundBySam.setSide(ReportSide.FOUND);
        foundBySam = reportRepository.saveAndFlush(foundBySam);

        Report foundByJane = newReport(jane, "Keys");
        foundByJane.setSide(ReportSide.FOUND);
        reportRepository.saveAndFlush(foundByJane);

        Report resolvedBySam = newReport(sam, "Phone");
        resolvedBySam.setSide(ReportSide.FOUND);
        resolvedBySam.setStatus(ReportStatus.RESOLVED);
        reportRepository.saveAndFlush(resolvedBySam);

        reportRepository.saveAndFlush(newReport(sam, "Lost umbrella"));

        List<Report> candidates = reportRepository.findBySideAndStatusAndOwnerIdNot(ReportSide.FOUND,
                ReportStatus.ACTIVE, jane.getId());

        assertThat(candidates).extracting(Report::getId).containsExactly(foundBySam.getId());
    }

    @Test
    void reportWithoutItemNameViolatesNotNullConstraint() {
        Report report = newReport(jane, null);

        assertThatThrownBy(() -> reportRepository.saveAndFlush(report))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
