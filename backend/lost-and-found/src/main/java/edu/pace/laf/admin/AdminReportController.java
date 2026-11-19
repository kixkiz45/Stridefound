package edu.pace.laf.admin;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.matching.ReportSide;
import jakarta.validation.Valid;

/** Admin review endpoints. {@code SecurityConfig} restricts {@code /api/admin/**} to the ADMIN role. */
@RestController
@RequestMapping("/api/admin/reports")
public class AdminReportController {
    private final AdminReportService service;

    public AdminReportController(AdminReportService service) {
        this.service = service;
    }

    /** GET /api/admin/reports?status=&amp;side= : reports of any status, newest first. */
    @GetMapping
    public List<AdminReportResponse> list(@RequestParam(required = false) ReportStatus status,
            @RequestParam(required = false) ReportSide side, Authentication authentication) {
        return service.list(authentication.getName(), status, side);
    }

    @GetMapping("/{id}")
    public AdminReportResponse get(@PathVariable Long id, Authentication authentication) {
        return service.get(authentication.getName(), id);
    }

    /** POST /api/admin/reports/{id}/remove : 200 with the removed report, 409 if it is not active. */
    @PostMapping("/{id}/remove")
    public AdminReportResponse remove(@PathVariable Long id, @Valid @RequestBody RemoveReportRequest request,
            Authentication authentication) {
        return service.remove(authentication.getName(), id, request.reason());
    }
}
