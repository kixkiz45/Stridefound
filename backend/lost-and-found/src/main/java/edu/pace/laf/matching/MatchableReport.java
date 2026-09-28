package edu.pace.laf.matching;

import java.time.LocalDate;

/**
 * The read-only view of a report that the matching engine needs.
 *
 * <p>Matching deliberately does not depend on the Report JPA entity (owned by
 * Stories 2, 3 and 6). A small adapter maps that entity into this record, so the
 * scoring rules can be unit tested without a database and do not break when the
 * entity gains new fields.</p>
 *
 * <p>Contact details (pickup instructions, shared email) are intentionally absent:
 * match results must never expose them. They belong on the details page only.</p>
 *
 * @param id          report id
 * @param ownerId     id of the user who posted the report
 * @param side        LOST or FOUND
 * @param active      true only while the report status is Active
 * @param itemName    short item name, e.g. "Black wallet"
 * @param category    category, e.g. "Wallet"
 * @param color       main color, e.g. "Black"
 * @param description free-text description
 * @param date        date lost (LOST reports) or date found (FOUND reports)
 * @param campus      campus, e.g. "NYC" or "Westchester"; may be null
 * @param place       place on campus, e.g. "Library"
 */
public record MatchableReport(
        Long id,
        Long ownerId,
        ReportSide side,
        boolean active,
        String itemName,
        String category,
        String color,
        String description,
        LocalDate date,
        String campus,
        String place) {
}
