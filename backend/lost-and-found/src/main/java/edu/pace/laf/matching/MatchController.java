package edu.pace.laf.matching;

import java.security.Principal;
import java.time.Instant;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edu.pace.laf.matching.dto.MatchResultResponse;
import edu.pace.laf.matching.dto.PossibleMatchesResponse;

/**
 * Story 5 API.
 *
 * <pre>
 * GET /api/reports/{reportId}/matches
 *   200  suggestions (possibly an empty list - that means "no matches", not an error)
 *   401  not signed in
 *   403  the report belongs to someone else
 *   404  no such report
 *   409  the report is resolved, withdrawn or removed
 *   503  matching is not connected to saved reports yet
 * </pre>
 * Every request recalculates, so the page's Refresh button simply calls this again.
 */
@RestController
@RequestMapping("/api/reports")
public class MatchController {

    private final MatchService matchService;
    private final CurrentUserResolver currentUser;

    public MatchController(MatchService matchService, CurrentUserResolver currentUser) {
        this.matchService = matchService;
        this.currentUser = currentUser;
    }

    @GetMapping("/{reportId}/matches")
    public PossibleMatchesResponse possibleMatches(@PathVariable Long reportId, Principal principal) {
        Long userId = currentUser.requireUserId(principal);
        MatchableReport report = matchService.requireOwnActiveReport(reportId, userId);
        var matches = matchService.rank(report).stream().map(MatchResultResponse::from).toList();
        MatchingProperties settings = matchService.properties();
        return new PossibleMatchesResponse(
                report.id(), report.itemName(), report.side().name(),
                settings.minimumScore(), settings.maxResults(), Instant.now(), matches);
    }
}
