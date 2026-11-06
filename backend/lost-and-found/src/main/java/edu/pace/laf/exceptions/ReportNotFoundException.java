package edu.pace.laf.exceptions;

/** Thrown when no report exists with the given id. {@code GlobalExceptionHandler} maps it to a 404 response. */
public class ReportNotFoundException extends RuntimeException {

    public ReportNotFoundException(String message) {
        super(message);
    }
}
