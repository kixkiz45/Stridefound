package edu.pace.laf.admin;

import java.time.Instant;
import java.time.LocalDate;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.matching.ReportSide;

/** A report as an admin sees it. Includes the owner's contact details, so only the admin API returns it. */
public record AdminReportResponse(Long id, ReportSide side, ReportStatus status, String itemName, String category,
        String color, String description, LocalDate date, String campus, String place, Instant createdAt,
        Instant resolvedAt, String ownerName, String ownerEmail, String removalReason, Instant removedAt,
        String removedByName) {

    static AdminReportResponse from(Report report) {
        return new AdminReportResponse(report.getId(), report.getSide(), report.getStatus(), report.getItemName(),
                report.getCategory(), report.getColor(), report.getDescription(), report.getEventDate(),
                report.getCampus(), report.getPlace(), report.getCreatedAt(), report.getResolvedAt(),
                report.getOwner().getName(), report.getOwner().getEmail(), report.getRemovalReason(),
                report.getRemovedAt(), report.getRemovedBy() == null ? null : report.getRemovedBy().getName());
    }
}
