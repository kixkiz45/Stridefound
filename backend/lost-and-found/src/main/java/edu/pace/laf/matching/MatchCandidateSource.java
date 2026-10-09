package edu.pace.laf.matching;

import java.util.List;
import java.util.Optional;

/**
 * Where the matching engine reads reports from.
 *
 * <p>The production implementation is a thin adapter over the Report repository
 * (see docs/matching/README.md, "Connecting to saved reports"). Tests use an
 * in-memory implementation.</p>
 */
public interface MatchCandidateSource {

    /** Any report by id, whatever its status. */
    Optional<MatchableReport> findReport(Long reportId);

    /**
     * Active reports on the given side that were NOT posted by {@code excludedOwnerId}.
     * Resolved, withdrawn and admin-removed reports must not be returned.
     */
    List<MatchableReport> findActiveCandidates(ReportSide side, Long excludedOwnerId);
}
