package edu.pace.laf.browse;

import java.time.LocalDate;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.matching.ReportSide;

/** Return item details only. Account and contact info stay out of Browse. */
public record BrowseReport(Long id, ReportSide side, ReportStatus status, String itemName,
        String category, String color, String description, LocalDate date, String campus, String place) {
    // Copy only these fields instead of sending the whole report and its owner.
    public static BrowseReport from(Report report) {
        return new BrowseReport(report.getId(), report.getSide(), report.getStatus(), report.getItemName(),
                report.getCategory(), report.getColor(), report.getDescription(), report.getEventDate(),
                report.getCampus(), report.getPlace());
    }
}
