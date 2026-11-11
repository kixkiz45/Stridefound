package edu.pace.laf.controllers;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edu.pace.laf.dto.CreateFoundReportRequest;
import edu.pace.laf.dto.CreateLostReportRequest;
import edu.pace.laf.dto.ReportResponse;
import edu.pace.laf.dto.UpdateReportRequest;
import edu.pace.laf.services.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * REST endpoints for creating and listing the logged-in user's lost and found reports.
 * All endpoints require an authenticated session.
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    /**
     * Creates an Active lost-item report owned by the logged-in user.
     *
     * @param request        the validated item details; missing fields and future dates are rejected with 400
     * @param authentication the current session; its name is the owner's email
     * @return 201 Created with a {@code Location} header and the saved report, including its matches link
     */
    @PostMapping("/lost")
    public ResponseEntity<ReportResponse> createLostReport(@Valid @RequestBody CreateLostReportRequest request,
            Authentication authentication) {
        ReportResponse created = reportService.createLostReport(authentication.getName(), request);
        return ResponseEntity.created(URI.create("/api/reports/" + created.id())).body(created);
    }

    /**
     * Creates an Active found-item report owned by the logged-in user.
     *
     * @param request        the validated item details; must include pickup instructions or email-sharing consent
     * @param authentication the current session; its name is the owner's email
     * @return 201 Created with a {@code Location} header and the saved report, including its matches link
     */
    @PostMapping("/found")
    public ResponseEntity<ReportResponse> createFoundReport(@Valid @RequestBody CreateFoundReportRequest request,
            Authentication authentication) {
        ReportResponse created = reportService.createFoundReport(authentication.getName(), request);
        return ResponseEntity.created(URI.create("/api/reports/" + created.id())).body(created);
    }

    /**
     * Lists every report (any status) owned by the logged-in user, newest first.
     *
     * @param authentication the current session; its name is the owner's email
     * @return the user's reports, or an empty list if they have none
     */
    @GetMapping("/mine")
    public List<ReportResponse> getMyReports(Authentication authentication) {
        return reportService.getMyReports(authentication.getName());
    }

    /**
     * Replaces the editable details of one of the logged-in user's own Active reports. Side and
     * status are not editable through this endpoint.
     *
     * @param id             the report to edit
     * @param request        the validated replacement details
     * @param authentication the current session; its name is the owner's email
     * @return the updated report
     */
    @PutMapping("/{id}")
    public ReportResponse updateReport(@PathVariable Long id, @Valid @RequestBody UpdateReportRequest request,
            Authentication authentication) {
        return reportService.updateReport(authentication.getName(), id, request);
    }

    /**
     * Withdraws one of the logged-in user's own Active reports; it stays in their history as
     * WITHDRAWN rather than being deleted.
     *
     * @param id             the report to withdraw
     * @param authentication the current session; its name is the owner's email
     * @return the updated report
     */
    @PostMapping("/{id}/withdraw")
    public ReportResponse withdrawReport(@PathVariable Long id, Authentication authentication) {
        return reportService.withdrawReport(authentication.getName(), id);
    }
}
