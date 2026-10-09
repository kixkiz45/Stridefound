package edu.pace.laf.matching;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Test double for the Report repository adapter. Behaves like the real query should. */
class InMemoryMatchCandidateSource implements MatchCandidateSource {

    private final Map<Long, MatchableReport> reports = new LinkedHashMap<>();

    InMemoryMatchCandidateSource(List<MatchableReport> initial) {
        initial.forEach(this::save);
    }

    void save(MatchableReport report) {
        reports.put(report.id(), report);
    }

    @Override
    public Optional<MatchableReport> findReport(Long reportId) {
        return Optional.ofNullable(reports.get(reportId));
    }

    @Override
    public List<MatchableReport> findActiveCandidates(ReportSide side, Long excludedOwnerId) {
        List<MatchableReport> result = new ArrayList<>();
        for (MatchableReport r : reports.values()) {
            if (r.active() && r.side() == side && !Objects.equals(r.ownerId(), excludedOwnerId)) {
                result.add(r);
            }
        }
        return result;
    }
}
