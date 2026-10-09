package edu.pace.laf.matching.exceptions;

/** Matching is not yet connected to saved reports. Answered with 503. */
public class MatchingUnavailableException extends RuntimeException {

    public MatchingUnavailableException() {
        super("Matching is not connected to saved reports yet.");
    }
}
