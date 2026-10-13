package edu.pace.laf.entities;

/**
 * Lifecycle state of a {@link Report}. Only {@link #ACTIVE} reports appear in search and matching.
 */
public enum ReportStatus {

    /** Open and visible; the default for a newly created report. */
    ACTIVE,

    /** Closed by its author after the item was returned. */
    RESOLVED,

    /** Closed by its author without a return; kept in the author's history. */
    WITHDRAWN,

    /** Taken down by an admin (for example a fake or duplicate report). */
    REMOVED
}
