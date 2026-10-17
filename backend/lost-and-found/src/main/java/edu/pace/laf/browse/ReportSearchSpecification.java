package edu.pace.laf.browse;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

/** Only show active reports that match all the selected filters. */
public final class ReportSearchSpecification {
    private ReportSearchSpecification() {}

    public static Specification<Report> matching(ReportSearchQuery filters) {
        return (root, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(cb.equal(root.get("status"), ReportStatus.ACTIVE));
            if (!filters.q().isEmpty()) {
                String pattern = ReportSearchQuery.literalContainsPattern(filters.q());
                // The keyword can match the item name or its description.
                conditions.add(cb.or(
                        cb.like(cb.lower(root.get("itemName")), pattern, '\\'),
                        cb.like(cb.lower(root.get("description")), pattern, '\\')));
            }
            if (filters.side() != null) conditions.add(cb.equal(root.get("side"), filters.side()));
            equalText(conditions, root, cb, "category", filters.category());
            equalText(conditions, root, cb, "color", filters.color());
            equalText(conditions, root, cb, "campus", filters.campus());
            equalText(conditions, root, cb, "place", filters.place());
            // Include reports on the start and end dates too.
            if (filters.dateFrom() != null) {
                conditions.add(cb.greaterThanOrEqualTo(root.get("eventDate"), filters.dateFrom()));
            }
            if (filters.dateTo() != null) {
                conditions.add(cb.lessThanOrEqualTo(root.get("eventDate"), filters.dateTo()));
            }
            // A report has to pass every filter, not just one of them.
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }

    private static void equalText(List<Predicate> conditions, Root<Report> root,
            CriteriaBuilder cb, String field, String value) {
        // Ignore blank filters and compare the selected text without case differences.
        if (!value.isEmpty()) {
            conditions.add(cb.equal(cb.lower(cb.trim(root.get(field))), value.toLowerCase(Locale.ROOT)));
        }
    }
}
