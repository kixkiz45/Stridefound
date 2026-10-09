package edu.pace.laf.matching;

/** One candidate report together with its score breakdown and the reason shown to the user. */
public record ScoredMatch(MatchableReport candidate, ScoreBreakdown breakdown, String reason) {

    public int score() {
        return breakdown.total();
    }
}
