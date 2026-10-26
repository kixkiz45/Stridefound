package edu.pace.laf.browse;

import java.util.List;

/** Send the reports and page counts to React. Page 0 is the first page. */
public record BrowseResults(List<BrowseReport> items, int page, int size, long totalItems, int totalPages) {
    public BrowseResults {
        // Keep callers from changing the returned list.
        items = List.copyOf(items);
    }
}
