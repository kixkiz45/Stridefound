package edu.pace.laf.dto;

import java.time.Instant;
import java.time.LocalDate;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.matching.ReportSide;

public record ReportResponse(Long id, ReportSide side, ReportStatus status, String itemName, String category,
        String color, String description, LocalDate date, String campus, String place, Instant createdAt,
        String matchesLink) {

    public static ReportResponse from(Report report) {
        return new ReportResponse(report.getId(), report.getSide(), report.getStatus(), report.getItemName(),
                report.getCategory(), report.getColor(), report.getDescription(), report.getEventDate(),
                report.getCampus(), report.getPlace(), report.getCreatedAt(),
                "/api/reports/" + report.getId() + "/matches");
    }
}
