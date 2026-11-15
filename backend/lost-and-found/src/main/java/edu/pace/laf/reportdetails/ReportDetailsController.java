package edu.pace.laf.reportdetails;

// Load return details and resolve reports using the current login.

import java.security.Principal;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportDetailsController {
    private final ReportDetailsService details;

    public ReportDetailsController(ReportDetailsService details) { this.details = details; }

    // Keep the existing Browse summary endpoint unchanged. Contact info is only on this endpoint.
    @GetMapping("/{reportId}/details")
    public ResponseEntity<ReportDetailsResponse> get(@PathVariable Long reportId, Principal principal) {
        return response(details.getDetails(principal == null ? null : principal.getName(), reportId));
    }

    // Uses the existing session and CSRF token. No owner ID is accepted from the browser.
    @PostMapping("/{reportId}/resolve")
    public ResponseEntity<ReportDetailsResponse> resolve(@PathVariable Long reportId, Principal principal) {
        return response(details.resolve(principal == null ? null : principal.getName(), reportId));
    }

    private ResponseEntity<ReportDetailsResponse> response(ReportDetailsResponse body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
