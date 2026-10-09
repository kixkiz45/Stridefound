package edu.pace.laf.matching;

import java.util.List;
import java.util.Optional;

import edu.pace.laf.matching.exceptions.MatchingUnavailableException;

/**
 * Placeholder used until the Report repository adapter is registered as a bean.
 * It keeps the application starting normally and makes the matches endpoint answer
 * 503 with a clear message instead of failing at startup.
 */
class NotConnectedCandidateSource implements MatchCandidateSource {

    @Override
    public Optional<MatchableReport> findReport(Long reportId) {
        throw new MatchingUnavailableException();
    }

    @Override
    public List<MatchableReport> findActiveCandidates(ReportSide side, Long excludedOwnerId) {
        throw new MatchingUnavailableException();
    }
}
