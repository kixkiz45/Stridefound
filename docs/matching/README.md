# Matching (Story 5) - design notes

Owner: Member 3. Covers Story 5 "View possible matches": matching rules, scoring,
explanations, the results page and matching test data.

## What it does

From one of your own **Active** reports, the app compares it with every **Active** report on
the other side (Lost vs Found) posted by **other users**, scores each pair out of 100, and
shows up to **5** suggestions scoring **35 or more** (team setting; the Project Plan started at 30), highest first, each with a short reason
and a Details button. Results are recalculated on every request; nothing is cached, so
Refresh always reflects new, edited, resolved, withdrawn and removed reports.

A score shows similarity. It is not a probability and does not prove ownership.

## Scoring rules (draft - needs team sign-off)

| Factor | Weight | Full points | Partial points | Zero |
|---|---|---|---|---|
| Category | 30 | same category (ignoring case) | - | different |
| Description | 25 | same words | scales with word overlap (Dice coefficient of item name + description, filler words removed, plurals folded) | no shared words |
| Color | 15 | same color | 8 when multi-color entries share a color ("Black/Red" vs "Black") | different |
| Date | 15 | same day | 1 day: 12, 2-3 days: 9, 4-7 days: 5 | more than 7 days, or found 2+ days *before* it was lost |
| Location | 15 | same place, same campus | 5 for same campus, different place | different campus |

Weights, minimum score and result limit are settings, not code. Defaults come from the
Project Plan and can be overridden in `application.properties`:

```properties
app.matching.category-weight=30
app.matching.description-weight=25
app.matching.color-weight=15
app.matching.date-weight=15
app.matching.location-weight=15
app.matching.minimum-score=30   # default; the team set 35 in application.properties
app.matching.max-results=5
```

The app refuses to start if the five weights do not add up to 100.

Ties are ordered by the closer date, then the most recently created report.

### Worked example (matches `MatchScorerTest.walletStoryWorkedExample`)

Lost: "Black wallet", Wallet, Black, "Small black leather wallet with a zip pocket.", Sep 10, NYC Library.
Found: "Black wallet", Wallet, Black, "Black leather wallet found on a library table.", Sep 11, NYC Library.

| Factor | Points | Why |
|---|---|---|
| Category | 30 | both Wallet |
| Description | 14 | 3 shared words (black, wallet, leather) of 6 + 5 -> 6/11 x 25 = 13.6 |
| Color | 15 | both Black |
| Date | 12 | found 1 day later |
| Location | 15 | both NYC Library |
| **Total** | **86** | Reason: "Same category, color and location. Similar description, 1 day apart." |

### Team decision: minimum score 35

With the Project Plan weights, **same day + same place alone scores exactly 30**. In the test data a found *water bottle* at the same place on the same day as the lost wallet scored 30, which met the original "at least 30" rule even though it is clearly a different item. **The team therefore set the minimum to 35** (`app.matching.minimum-score=35` in application.properties), so time and place alone are no longer enough; at least one property of the item itself (category, description or color) must also match.

Options the team considered: keep 30 (follows the plan, and the reason text shows the match is
weak), **raise the minimum to 35 (chosen: one config line, already tested)**, or require at least
one item-describing factor to score (more code).

## API

`GET /api/reports/{reportId}/matches` (signed-in session required)

```json
{
  "reportId": 1,
  "itemName": "Black wallet",
  "type": "LOST",
  "minimumScore": 35,
  "maxResults": 5,
  "calculatedAt": "2026-09-25T14:03:11Z",
  "matches": [
    {
      "reportId": 2, "itemName": "Black wallet", "type": "FOUND",
      "category": "Wallet", "color": "Black", "date": "2026-09-11",
      "campus": "NYC", "place": "Library",
      "score": 86,
      "reason": "Same category, color and location. Similar description, 1 day apart.",
      "breakdown": { "category": 30, "description": 14, "color": 15, "date": 12, "location": 15 }
    }
  ]
}
```

| Status | Meaning |
|---|---|
| 200 | Suggestions. An empty `matches` list means "no matches", not an error. |
| 401 | Not signed in (answered by the team's login rules in `SecurityConfig`, or by matching if the session has no account) |
| 403 | The report belongs to someone else |
| 404 | No such report |
| 409 | The report is resolved, withdrawn or removed |
| 503 | Matching is not connected to saved reports (only possible before `ReportMatchCandidateSource` existed) |

Errors use the shared `ApiError` body. Results never contain pickup instructions or emails.
The Details button opens Browse's read-only item popup (`GET /api/reports/{id}`, Story 4),
which does not contain them either.

## Code map

Backend, package `edu.pace.laf.matching`:

| Class | Job |
|---|---|
| `MatchingProperties` | weights and limits (`app.matching.*`), validated |
| `TextSimilarity` | word-overlap similarity for descriptions |
| `MatchScorer` | the five factor rules, symmetric (works in both directions) |
| `MatchReasonBuilder` | turns points into the short reason text |
| `MatchService` | eligibility, threshold, ranking, top 5; owner/active checks |
| `MatchController` | the endpoint above |
| `MatchCandidateSource` | interface to saved reports (adapter below) |
| `MatchableReport`, `ReportSide` | the read-only report view matching needs |
| `CurrentUserResolver` | session principal (email, as set by Story 1 login) -> user id via `UserRepository.findByEmail` |
| `MatchingConfig` | Spring wiring |
| `exceptions/*` | matching errors + a handler scoped to `MatchController` |

The engine classes are plain Java, so the JUnit tests need no database or Spring context.
The matching exception handler is scoped to `MatchController` and ordered first, so it does
not modify or conflict with the shared `GlobalExceptionHandler`.

Frontend, `frontend/src/features/matching/`: `PossibleMatchesPage.jsx`, `MatchCard.jsx`,
`matchingApi.js`, `formatters.js`, `possibleMatches.css` (classes prefixed `pm-`, colors taken
from the shared tokens in `src/index.css`). The API call goes through the team's shared
`apiRequest` in `src/api/client.js`. The page is registered in `App.jsx` at
`/my-reports/:id/matches` inside `ProtectedRoute` (it replaced the team's placeholder
`MatchesPage`), and My Reports links to it with "View possible matches". It renders a
`<section>` because the shared `AppLayout` already provides `<main>`. Details opens Story 4's
`ReportSummaryDialog` (imported from `features/browse`, unchanged), so an item looks the same
whether it was found through Browse or through matching.

## Connecting to saved reports

`ReportMatchCandidateSource` maps the `Report` entity into matching. It was added by Member 1
together with Story 3 (found reports, PR #15), along with one query in `ReportRepository`
(Spring builds the SQL from the method name). Because it is a Spring bean, `MatchingConfig`
uses it instead of the "not connected" placeholder, which made the endpoint answer 503 before
reports existed. The entity already uses matching's `ReportSide` for lost/found, and the date
field is `eventDate`. Matching never copies the found report's pickup instructions or
email-sharing choice.

```java
List<Report> findBySideAndStatusAndOwnerIdNot(ReportSide side, ReportStatus status, Long ownerId);
```

```java
@Component
@RequiredArgsConstructor
public class ReportMatchCandidateSource implements MatchCandidateSource {

    private final ReportRepository reportRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<MatchableReport> findReport(Long reportId) {
        return reportRepository.findById(reportId).map(ReportMatchCandidateSource::toMatchable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MatchableReport> findActiveCandidates(ReportSide side, Long excludedOwnerId) {
        return reportRepository.findBySideAndStatusAndOwnerIdNot(side, ReportStatus.ACTIVE, excludedOwnerId)
                .stream()
                .map(ReportMatchCandidateSource::toMatchable)
                .toList();
    }

    private static MatchableReport toMatchable(Report report) {
        return new MatchableReport(report.getId(), report.getOwner().getId(), report.getSide(),
                report.getStatus() == ReportStatus.ACTIVE, report.getItemName(), report.getCategory(),
                report.getColor(), report.getDescription(), report.getEventDate(), report.getCampus(),
                report.getPlace());
    }
}
```

It is tested by `ReportMatchCandidateSourceTest` (field mapping and the query it asks for) and
`MatchesWithSavedReportsTest` (the whole path against the H2 database).

## Tests

`src/test/java/edu/pace/laf/matching/` - 67 JUnit 5 test runs: `TextSimilarityTest`,
`MatchScorerTest`, `MatchReasonBuilderTest`, `MatchServiceTest`, `MatchingPropertiesTest`,
`MatchControllerTest`, `ReportMatchCandidateSourceTest`, `MatchesEndpointSecurityTest`
(real HTTP requests through the team's `SecurityConfig`), and `MatchesWithSavedReportsTest`
(saves the wallet story in the H2 database and checks 86, 64, 30 over HTTP; this test pins the
minimum to the Project Plan default of 30 so it checks the connection, not the tuned cutoff).
Fictional data lives in `MatchingTestData` (the Project Plan wallet story).
Run with `./mvnw test -Dtest='edu.pace.laf.matching.*Test'`.

## Demo data

`MatchingDemoData` (profile `us5-demo`, named like Browse's `us4-demo`) creates fictional
accounts and the wallet-story reports at
startup, because the H2 database is emptied on every restart:
`./mvnw spring-boot:run -Dspring-boot.run.profiles=us5-demo`, then sign in as
`demo.student@pace.edu`, `demo.faculty@pace.edu` or `demo.finder@pace.edu` (password
`demo-password`). On a fresh start the student's Black wallet is report 1 (matches 86 and 64 at the team's minimum of 35),
the faculty member's found wallet is report 2, and the student's Laptop charger (report 6) has
no matches. Found reports can also be posted on the site (Report Item, Story 3). Member 1's `dev`
profile seeds a different, smaller set of accounts and reports.
Like Browse's demo, it refuses to run on anything but the in-memory H2 database.

## Known limitations

- Synonyms ("purse" vs "wallet") are not recognised (Project Plan future improvement).
- Dates are compared by day only; there is no time of day.
- Scoring runs in memory over all Active opposite-side reports, which is fine for one
  university's volume; a large deployment would pre-filter in SQL.
