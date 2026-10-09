package edu.pace.laf.matching.dto;

import java.time.Instant;
import java.util.List;

/** Body of GET /api/reports/{reportId}/matches. */
public record PossibleMatchesResponse(
        Long reportId,
        String itemName,
        String type,
        int minimumScore,
        int maxResults,
        Instant calculatedAt,
        List<MatchResultResponse> matches) {
}
