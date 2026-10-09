package edu.pace.laf.services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.pace.laf.dto.CreateLostReportRequest;
import edu.pace.laf.dto.ReportResponse;
import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.exceptions.UserNotFoundException;
import edu.pace.laf.matching.ReportSide;
import edu.pace.laf.repositories.ReportRepository;
import edu.pace.laf.repositories.UserRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportRepository reportRepository;
    private final UserRepository userRepository;

    /**
     * Saves a new Active LOST report under the given user, trimming surrounding whitespace from the text fields.
     *
     * @param ownerEmail the logged-in user's email
     * @param request    the already-validated item details
     * @return the saved report
     * @throws UserNotFoundException if no user has the given email
     */
    @Transactional
    public ReportResponse createLostReport(String ownerEmail, CreateLostReportRequest request) {
        User owner = findOwner(ownerEmail);
        Report report = Report.builder()
                .side(ReportSide.LOST)
                .status(ReportStatus.ACTIVE)
                .itemName(request.itemName().trim())
                .category(request.category().trim())
                .color(request.color().trim())
                .description(request.description().trim())
                .eventDate(request.date())
                .campus(request.campus().trim())
                .place(request.place().trim())
                .owner(owner)
                .build();
        return ReportResponse.from(reportRepository.save(report));
    }

    /**
     * Returns all of the user's reports regardless of status, newest first.
     *
     * @param ownerEmail the logged-in user's email
     * @throws UserNotFoundException if no user has the given email
     */
    @Transactional(readOnly = true)
    public List<ReportResponse> getMyReports(String ownerEmail) {
        User owner = findOwner(ownerEmail);
        return reportRepository.findByOwnerIdOrderByCreatedAtDescIdDesc(owner.getId()).stream()
                .map(ReportResponse::from)
                .toList();
    }

    /**
     * Looks up the report owner by email.
     *
     * @param email the logged-in user's email
     * @return the matching user
     * @throws UserNotFoundException if no user has the given email
     */
    private User findOwner(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("No user found for the current session"));
    }
}
