package edu.pace.laf.matching.exceptions;

/** No signed-in user could be found for the request. Answered with 401. */
public class NotSignedInException extends RuntimeException {

    public NotSignedInException() {
        super("Sign in to view possible matches.");
    }
}
