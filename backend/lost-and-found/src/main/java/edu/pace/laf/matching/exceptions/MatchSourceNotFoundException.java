package edu.pace.laf.matching.exceptions;

/** The report whose matches were requested does not exist. Answered with 404. */
public class MatchSourceNotFoundException extends RuntimeException {

    public MatchSourceNotFoundException(Long reportId) {
        super("Report " + reportId + " was not found.");
    }
}
