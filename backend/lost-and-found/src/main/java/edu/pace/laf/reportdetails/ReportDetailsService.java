package edu.pace.laf.reportdetails;

// Check who can view or resolve the report before changing anything.

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.exceptions.UserNotFoundException;
import edu.pace.laf.repositories.ReportRepository;
import edu.pace.laf.repositories.UserRepository;

@Service
public class ReportDetailsService {
    private final ReportRepository reports;
    private final UserRepository users;

    public ReportDetailsService(ReportRepository reports, UserRepository users) {
        this.reports = reports;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public ReportDetailsResponse getDetails(String email, Long reportId) {
        checkId(reportId);
        User viewer = currentUser(email);
        Report report = reports.findById(reportId).orElseThrow(ReportDetailsService::unavailable);
        boolean own = ReportAccess.isOwner(viewer.getId(), report.getOwner().getId());
        if (!ReportAccess.canView(own, report.getStatus())) throw unavailable();
        return ReportDetailsResponse.from(report, viewer.getId());
    }

    @Transactional
    public ReportDetailsResponse resolve(String email, Long reportId) {
        checkId(reportId);
        User viewer = currentUser(email);
        Report report = reports.findForChange(reportId).orElseThrow(ReportDetailsService::unavailable);
        if (!ReportAccess.isOwner(viewer.getId(), report.getOwner().getId())) {
            throw new ReportDetailsException(403, "You can only resolve your own report.");
        }
        // A repeated request returns the same result without changing the original resolved date.
        if (report.getStatus() == ReportStatus.RESOLVED) {
            return ReportDetailsResponse.from(report, viewer.getId());
        }
        if (!ReportAccess.canResolve(true, report.getStatus())) {
            throw new ReportDetailsException(409, "Only active reports can be resolved.");
        }
        report.setStatus(ReportStatus.RESOLVED);
        // Match the database timestamp precision so a retry returns the same saved date.
        report.setResolvedAt(Instant.now().truncatedTo(ChronoUnit.MICROS));
        reports.saveAndFlush(report);
        // Do not close the other person's report, even if it looks like a match.
        return ReportDetailsResponse.from(report, viewer.getId());
    }

    private User currentUser(String email) {
        if (email == null || email.isBlank()) throw new UserNotFoundException("Please log in again.");
        return users.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("No user found for the current session"));
    }

    private static void checkId(Long reportId) {
        if (reportId == null || reportId <= 0) throw new ReportDetailsException(400, "Use a valid report number.");
    }

    private static ReportDetailsException unavailable() {
        return new ReportDetailsException(404, "This report is unavailable or no longer active.");
    }
}
