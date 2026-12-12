package edu.pace.laf.admin;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.exceptions.UserNotFoundException;
import edu.pace.laf.matching.ReportSide;
import edu.pace.laf.repositories.ReportRepository;
import edu.pace.laf.repositories.UserRepository;

/** Admin review: list and view reports of any status, and remove an active report with a reason. */
@Service
public class AdminReportService {
    static final int MAX_REASON_LENGTH = 500;

    private final ReportRepository reports;
    private final UserRepository users;

    public AdminReportService(ReportRepository reports, UserRepository users) {
        this.reports = reports;
        this.users = users;
    }

    /** Lists reports newest first; a null status or side means "any". */
    @Transactional(readOnly = true)
    public List<AdminReportResponse> list(String adminEmail, ReportStatus status, ReportSide side) {
        requireAdmin(adminEmail);
        Specification<Report> spec = (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> conditions = new ArrayList<>();
            if (status != null) conditions.add(cb.equal(root.get("status"), status));
            if (side != null) conditions.add(cb.equal(root.get("side"), side));
            return cb.and(conditions.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
        return reports.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt", "id")).stream()
                .map(AdminReportResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminReportResponse get(String adminEmail, Long reportId) {
        requireAdmin(adminEmail);
        return AdminReportResponse.from(reports.findById(reportId).orElseThrow(AdminReportService::notFound));
    }

    /**
     * Removes an ACTIVE report, recording the reason, the admin and the time.
     *
     * @throws AdminException 400 for a blank or too-long reason, 403 for a non-admin, 404 for an unknown report,
     *                        409 if the report is not active (including already removed)
     */
    @Transactional
    public AdminReportResponse remove(String adminEmail, Long reportId, String reason) {
        User admin = requireAdmin(adminEmail);
        String cleaned = reason == null ? "" : reason.trim();
        if (cleaned.isEmpty()) throw new AdminException(400, "A removal reason is required.");
        if (cleaned.length() > MAX_REASON_LENGTH) {
            throw new AdminException(400, "Reason must be " + MAX_REASON_LENGTH + " characters or fewer.");
        }
        // Lock the row so a concurrent resolve, withdraw or edit cannot overwrite the removal.
        Report report = reports.findForChange(reportId).orElseThrow(AdminReportService::notFound);
        if (report.getStatus() != ReportStatus.ACTIVE) {
            throw new AdminException(409, "Only active reports can be removed.");
        }
        report.setStatus(ReportStatus.REMOVED);
        report.setRemovalReason(cleaned);
        report.setRemovedBy(admin);
        report.setRemovedAt(Instant.now().truncatedTo(ChronoUnit.MICROS));
        return AdminReportResponse.from(reports.saveAndFlush(report));
    }

    // The URL rule already blocks non-admins; checking again keeps the service safe if it is reused.
    private User requireAdmin(String email) {
        if (email == null || email.isBlank()) throw new UserNotFoundException("Please log in again.");
        User user = users.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("No user found for the current session"));
        if (user.getUserType() != UserType.ADMIN) throw new AdminException(403, "Admin access is required.");
        return user;
    }

    private static AdminException notFound() {
        return new AdminException(404, "Report not found.");
    }
}
