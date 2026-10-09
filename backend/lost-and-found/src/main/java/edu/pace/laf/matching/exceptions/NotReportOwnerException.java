package edu.pace.laf.matching.exceptions;

/** Matches can only be opened from the signed-in user's own reports. Answered with 403. */
public class NotReportOwnerException extends RuntimeException {

    public NotReportOwnerException() {
        super("You can only view matches for your own reports.");
    }
}
