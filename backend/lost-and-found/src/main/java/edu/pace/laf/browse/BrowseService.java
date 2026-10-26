package edu.pace.laf.browse;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.exceptions.UserNotFoundException;
import edu.pace.laf.repositories.ReportRepository;
import edu.pace.laf.repositories.UserRepository;

/** Search the reports already saved by the other pages. */
@Service
@Transactional(readOnly = true)
public class BrowseService {
    // Show the latest lost/found dates first. Use the created time and ID to break ties.
    private static final Sort NEWEST_FIRST = Sort.by(
            Sort.Order.desc("eventDate"), Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
    private final ReportRepository reports;
    private final UserRepository users;

    public BrowseService(ReportRepository reports, UserRepository users) {
        this.reports = reports;
        this.users = users;
    }

    public BrowseResults search(String email, ReportSearchQuery filters) {
        requireAccount(email);
        // Apply every selected filter before getting this page of results.
        Page<Report> page = reports.findAll(ReportSearchSpecification.matching(filters),
                PageRequest.of(filters.page(), filters.size(), NEWEST_FIRST));
        return new BrowseResults(page.getContent().stream().map(BrowseReport::from).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    public BrowseReport findActive(String email, Long id) {
        requireAccount(email);
        // Check again in case the report was closed after the card loaded.
        Report report = reports.findById(id)
                .filter(found -> found.getStatus() == ReportStatus.ACTIVE)
                .orElseThrow(ActiveReportNotFoundException::new);
        return BrowseReport.from(report);
    }

    // A saved session is not enough if the account has since been removed.
    private void requireAccount(String email) {
        if (email == null || !users.existsByEmail(email)) {
            throw new UserNotFoundException("Sign in again to browse reports.");
        }
    }
}
