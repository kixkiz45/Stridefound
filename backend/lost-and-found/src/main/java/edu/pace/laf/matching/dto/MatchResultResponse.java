package edu.pace.laf.matching.dto;

import java.time.LocalDate;

import edu.pace.laf.matching.ScoredMatch;

/**
 * One suggestion on the Possible matches page. Contains no contact details: pickup
 * instructions and shared emails are only shown on the report details page.
 */
public record MatchResultResponse(
        Long reportId,
        String itemName,
        String type,
        String category,
        String color,
        LocalDate date,
        String campus,
        String place,
        int score,
        String reason,
        Breakdown breakdown) {

    /** Points per factor, so a score can be explained and checked against the rules. */
    public record Breakdown(int category, int description, int color, int date, int location) {
    }

    public static MatchResultResponse from(ScoredMatch match) {
        var c = match.candidate();
        var b = match.breakdown();
        return new MatchResultResponse(
                c.id(), c.itemName(), c.side().name(), c.category(), c.color(), c.date(),
                c.campus(), c.place(), match.score(), match.reason(),
                new Breakdown(b.category(), b.description(), b.color(), b.date(), b.location()));
    }
}
