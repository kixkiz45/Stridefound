package edu.pace.laf.reportdetails;

import java.time.Instant;
import java.time.LocalDate;
import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.matching.ReportSide;

/** Return only the fields this page needs. Never return the account object or password hash. */
public record ReportDetailsResponse(Long id, ReportSide side, ReportStatus status, String itemName,
        String category, String color, String description, LocalDate date, String campus, String place,
        Instant createdAt, Instant resolvedAt, boolean isOwner, boolean canResolve,
        String pickupInstructions, String contactEmail, String removalReason, Instant removedAt) {

    static ReportDetailsResponse from(Report report, Long viewerId) {
        boolean own = ReportAccess.isOwner(viewerId, report.getOwner().getId());
        // Check consent here, before the response leaves Java, not just in React.
        String email = ReportAccess.canShareEmail(report.getSide(), report.getStatus(), report.isShareEmail())
                ? report.getOwner().getEmail() : null;
        String pickup = ReportAccess.canShowReturnInfo(report.getSide(), report.getStatus())
                ? report.getPickupInstructions() : null;
        return new ReportDetailsResponse(report.getId(), report.getSide(), report.getStatus(),
                report.getItemName(), report.getCategory(), report.getColor(), report.getDescription(),
                report.getEventDate(), report.getCampus(), report.getPlace(), report.getCreatedAt(),
                report.getResolvedAt(), own, ReportAccess.canResolve(own, report.getStatus()), pickup, email,
                report.getRemovalReason(), report.getRemovedAt());
    }
}
