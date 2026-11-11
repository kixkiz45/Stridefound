package edu.pace.laf.exceptions;

/**
 * Thrown when the signed-in user tries to edit or withdraw a report they do not own.
 * {@code GlobalExceptionHandler} maps it to a 403 response.
 */
public class NotReportOwnerException extends RuntimeException {

    public NotReportOwnerException(String message) {
        super(message);
    }
}
