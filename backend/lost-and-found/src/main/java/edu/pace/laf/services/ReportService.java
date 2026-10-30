package edu.pace.laf.services;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.pace.laf.dto.CreateFoundReportRequest;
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
        Report report = baseReport(ReportSide.LOST, owner, request.itemName(), request.category(), request.color(),
                request.description(), request.date(), request.campus(), request.place()).build();
        return ReportResponse.from(reportRepository.save(report));
    }

    /**
     * Saves a new Active FOUND report under the given user, trimming surrounding whitespace from the text
     * fields. Blank pickup instructions are stored as null.
     *
     * @param ownerEmail the logged-in user's email
     * @param request    the already-validated item details, including pickup instructions and/or email consent
     * @return the saved report
     * @throws UserNotFoundException if no user has the given email
     */
    @Transactional
    public ReportResponse createFoundReport(String ownerEmail, CreateFoundReportRequest request) {
        User owner = findOwner(ownerEmail);
        String pickupInstructions = request.pickupInstructions() == null || request.pickupInstructions().isBlank()
                ? null
                : request.pickupInstructions().trim();
        Report report = baseReport(ReportSide.FOUND, owner, request.itemName(), request.category(), request.color(),
                request.description(), request.date(), request.campus(), request.place())
                .pickupInstructions(pickupInstructions)
                .shareEmail(Boolean.TRUE.equals(request.shareEmail()))
                .build();
        return ReportResponse.from(reportRepository.save(report));
    }

    private Report.ReportBuilder baseReport(ReportSide side, User owner, String itemName, String category,
            String color, String description, LocalDate date, String campus, String place) {
        return Report.builder()
                .side(side)
                .status(ReportStatus.ACTIVE)
                .itemName(itemName.trim())
                .category(category.trim())
                .color(color.trim())
                // Optional on the form; stored as an empty string so the column stays non-null.
                .description(description == null ? "" : description.trim())
                .eventDate(date)
                .campus(campus.trim())
                .place(place.trim())
                .owner(owner);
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
