package edu.pace.laf.reportdetails;

import java.util.Objects;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.matching.ReportSide;

/** The same rules apply to students and faculty. */
public final class ReportAccess {
    private ReportAccess() {}

    public static boolean isOwner(Long viewerId, Long ownerId) {
        return viewerId != null && ownerId != null && Objects.equals(viewerId, ownerId);
    }

    // Anyone signed in can read active reports. Closed reports stay with their author.
    public static boolean canView(boolean isOwner, ReportStatus status) {
        return status != null && (status == ReportStatus.ACTIVE || isOwner);
    }

    public static boolean canResolve(boolean isOwner, ReportStatus status) {
        return isOwner && status == ReportStatus.ACTIVE;
    }

    public static boolean canShowReturnInfo(ReportSide side, ReportStatus status) {
        return side == ReportSide.FOUND && status == ReportStatus.ACTIVE;
    }

    public static boolean canShareEmail(ReportSide side, ReportStatus status, boolean shareEmail) {
        return canShowReturnInfo(side, status) && shareEmail;
    }
}
