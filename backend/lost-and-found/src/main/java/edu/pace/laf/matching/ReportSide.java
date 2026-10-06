package edu.pace.laf.matching;

/**
 * Whether a report describes a lost item or a found item.
 * A lost report is only ever matched against found reports, and the reverse.
 */
public enum ReportSide {
    LOST,
    FOUND;

    public ReportSide opposite() {
        return this == LOST ? FOUND : LOST;
    }
}
