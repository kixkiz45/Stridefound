// Check the same access rules for students and faculty.
package edu.pace.laf.reportdetails;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.matching.ReportSide;

class ReportAccessTest {
    @Test void ownerIdsMustBothExistAndMatch() {
        assertTrue(ReportAccess.isOwner(1L, 1L));
        assertFalse(ReportAccess.isOwner(1L, 2L));
        assertFalse(ReportAccess.isOwner(null, null));
        assertFalse(ReportAccess.isOwner(1L, null));
    }

    @Test void onlyAuthorsCanReadClosedReports() {
        for (ReportStatus status : ReportStatus.values()) {
            assertTrue(ReportAccess.canView(true, status));
            assertEquals(status == ReportStatus.ACTIVE, ReportAccess.canView(false, status));
        }
        assertFalse(ReportAccess.canView(true, null));
    }

    @Test void resolvingNeedsBothOwnershipAndActiveStatus() {
        for (ReportStatus status : ReportStatus.values()) {
            assertEquals(status == ReportStatus.ACTIVE, ReportAccess.canResolve(true, status));
            assertFalse(ReportAccess.canResolve(false, status));
        }
    }

    @Test void emailNeedsConsentOnAnActiveFoundReport() {
        for (ReportSide side : ReportSide.values()) {
            for (ReportStatus status : ReportStatus.values()) {
                boolean foundAndActive = side == ReportSide.FOUND && status == ReportStatus.ACTIVE;
                assertEquals(foundAndActive, ReportAccess.canShowReturnInfo(side, status));
                assertEquals(foundAndActive, ReportAccess.canShareEmail(side, status, true));
                assertFalse(ReportAccess.canShareEmail(side, status, false));
            }
        }
    }
}
