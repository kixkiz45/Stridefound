package edu.pace.laf.matching;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import edu.pace.laf.matching.exceptions.MatchSourceNotFoundException;
import edu.pace.laf.matching.exceptions.NotReportOwnerException;
import edu.pace.laf.matching.exceptions.ReportNotActiveException;

/**
 * Story 5 - View possible matches.
 *
 * <p>Given one of the signed-in user's Active reports, compares it with every Active
 * report on the opposite side (Lost vs Found) posted by other users, and returns up to
 * {@code maxResults} suggestions scoring at least {@code minimumScore}, highest first.</p>
 *
 * <p>Results are calculated fresh on every call and nothing is cached or saved, so
 * "Refresh" always reflects the latest reports: new posts can appear, edits can change a
 * score, and resolved, withdrawn or removed reports drop out.</p>
 */
public class MatchService {

    /** Highest score first; then the closer date; then the most recently created report. */
    static final Comparator<ScoredMatch> RANKING = Comparator
            .comparingInt(ScoredMatch::score).reversed()
            .thenComparingInt((ScoredMatch m) -> m.breakdown().dayGap() == null
                    ? Integer.MAX_VALUE
                    : Math.abs(m.breakdown().dayGap()))
            .thenComparing((ScoredMatch m) -> m.candidate().id(), Comparator.nullsLast(Comparator.reverseOrder()));

    private final MatchCandidateSource source;
    private final MatchScorer scorer;
    private final MatchReasonBuilder reasons;
    private final MatchingProperties properties;

    public MatchService(MatchCandidateSource source, MatchingProperties properties) {
        this.source = Objects.requireNonNull(source);
        this.properties = Objects.requireNonNull(properties);
        this.scorer = new MatchScorer(properties);
        this.reasons = new MatchReasonBuilder(properties);
    }

    /** Loads the report the user is asking about and checks they may see its matches. */
    public MatchableReport requireOwnActiveReport(Long reportId, Long currentUserId) {
        MatchableReport report = source.findReport(reportId)
                .orElseThrow(() -> new MatchSourceNotFoundException(reportId));
        if (!Objects.equals(report.ownerId(), currentUserId)) {
            throw new NotReportOwnerException();
        }
        if (!report.active()) {
            throw new ReportNotActiveException();
        }
        return report;
    }

    /** Suggested matches for the given report, best first. May be empty. */
    public List<ScoredMatch> findMatches(Long reportId, Long currentUserId) {
        return rank(requireOwnActiveReport(reportId, currentUserId));
    }

    /** Scores, filters and ranks candidates for an already-authorised report. */
    public List<ScoredMatch> rank(MatchableReport report) {
        ReportSide wanted = report.side().opposite();
        return source.findActiveCandidates(wanted, report.ownerId()).stream()
                // Defensive re-checks: never trust the query alone for eligibility rules.
                .filter(MatchableReport::active)
                .filter(c -> c.side() == wanted)
                .filter(c -> !Objects.equals(c.ownerId(), report.ownerId()))
                .filter(c -> !Objects.equals(c.id(), report.id()))
                .map(c -> {
                    ScoreBreakdown breakdown = scorer.score(report, c);
                    return new ScoredMatch(c, breakdown, reasons.build(breakdown));
                })
                .filter(m -> m.score() >= properties.minimumScore())
                .sorted(RANKING)
                .limit(properties.maxResults())
                .toList();
    }

    public MatchingProperties properties() {
        return properties;
    }
}
