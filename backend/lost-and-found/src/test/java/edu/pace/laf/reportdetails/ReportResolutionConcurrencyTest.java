package edu.pace.laf.reportdetails;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import edu.pace.laf.dto.UpdateReportRequest;
import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.exceptions.ReportNotActiveException;
import edu.pace.laf.matching.ReportSide;
import edu.pace.laf.repositories.ReportRepository;
import edu.pace.laf.repositories.UserRepository;
import edu.pace.laf.services.ReportService;

// Check two requests using separate transactions, not just two clicks in the browser.
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:us7_concurrency;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"})
class ReportResolutionConcurrencyTest {
    private static final String EMAIL = "us7-concurrency@pace.edu";
    @Autowired private ReportRepository reports;
    @Autowired private UserRepository users;
    @Autowired private ReportDetailsService details;
    @Autowired private ReportService reportService;
    private Long reportId;

    @BeforeEach void setup() {
        reports.deleteAll();
        users.deleteAll();
        User owner = users.saveAndFlush(User.builder().name("Test student").email(EMAIL)
                .passwordHash("test-only").userType(UserType.STUDENT).build());
        reportId = reports.saveAndFlush(Report.builder().owner(owner).side(ReportSide.LOST)
                .itemName("Wallet").category("Wallet").color("Black").description("Test wallet")
                .eventDate(LocalDate.now().minusDays(1)).campus("NYC").place("Library").build()).getId();
    }

    @Test void simultaneousResolveRequestsKeepTheSameDate() throws Exception {
        List<ReportDetailsResponse> results = together(
                () -> details.resolve(EMAIL, reportId), () -> details.resolve(EMAIL, reportId));
        assertThat(results.get(0).status()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(results.get(1).status()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(results.get(0).resolvedAt()).isEqualTo(results.get(1).resolvedAt());
        Report saved = reports.findById(reportId).orElseThrow();
        assertThat(saved.getResolvedAt()).isEqualTo(results.get(0).resolvedAt());
        assertThat(reports.count()).isEqualTo(1);
    }

    @Test void editingCannotReopenAReportWhileItIsResolved() throws Exception {
        UpdateReportRequest edit = new UpdateReportRequest("Updated wallet", "Wallet", "Black", "Updated",
                LocalDate.now().minusDays(1), "NYC", "Library", null, false);
        List<String> results = together(
                () -> attempt(() -> details.resolve(EMAIL, reportId)),
                () -> attempt(() -> reportService.updateReport(EMAIL, reportId, edit)));
        assertThat(results.get(0)).isEqualTo("ok");
        assertThat(results.get(1)).isIn("ok", "closed");
        Report saved = reports.findById(reportId).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(saved.getResolvedAt()).isNotNull();
    }

    @Test void withdrawingAndResolvingCannotBothChangeTheStatus() throws Exception {
        List<String> results = together(
                () -> attempt(() -> details.resolve(EMAIL, reportId)),
                () -> attempt(() -> reportService.withdrawReport(EMAIL, reportId)));
        assertThat(results).containsExactlyInAnyOrder("ok", "closed");
        Report saved = reports.findById(reportId).orElseThrow();
        assertThat(saved.getStatus()).isIn(ReportStatus.RESOLVED, ReportStatus.WITHDRAWN);
        if (saved.getStatus() == ReportStatus.RESOLVED) assertThat(saved.getResolvedAt()).isNotNull();
        else assertThat(saved.getResolvedAt()).isNull();
    }

    private String attempt(Runnable action) {
        try {
            action.run();
            return "ok";
        } catch (ReportNotActiveException e) {
            return "closed";
        } catch (ReportDetailsException e) {
            if (e.getStatus() == 409) return "closed";
            throw e;
        }
    }

    // Start both calls together and wait for their transactions to finish.
    private <T> List<T> together(Callable<T> first, Callable<T> second) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var a = pool.submit(() -> { ready.countDown(); start.await(); return first.call(); });
            var b = pool.submit(() -> { ready.countDown(); start.await(); return second.call(); });
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            return List.of(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS));
        } finally {
            start.countDown();
            pool.shutdownNow();
        }
    }
}
