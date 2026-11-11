package edu.pace.laf.exceptions;

/**
 * Thrown when an edited FOUND report would have neither pickup instructions nor email-sharing consent.
 * {@code GlobalExceptionHandler} maps it to a 400 response.
 */
public class ContactMethodMissingException extends RuntimeException {

    public ContactMethodMissingException(String message) {
        super(message);
    }
}
