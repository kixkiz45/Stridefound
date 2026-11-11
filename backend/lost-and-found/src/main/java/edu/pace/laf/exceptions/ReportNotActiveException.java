package edu.pace.laf.exceptions;

/**
 * Thrown when the signed-in user tries to edit or withdraw a report that is not Active.
 * {@code GlobalExceptionHandler} maps it to a 409 response.
 */
public class ReportNotActiveException extends RuntimeException {

    public ReportNotActiveException(String message) {
        super(message);
    }
}
