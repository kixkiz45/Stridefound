package edu.pace.laf.matching.exceptions;

/** Resolved, withdrawn and removed reports are not matched. Answered with 409. */
public class ReportNotActiveException extends RuntimeException {

    public ReportNotActiveException() {
        super("This report is closed, so it is no longer matched.");
    }
}
