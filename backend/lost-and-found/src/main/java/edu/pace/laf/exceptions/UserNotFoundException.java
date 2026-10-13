package edu.pace.laf.exceptions;

/**
 * Thrown when the user identified by the current session no longer exists, for example because the account
 * was deleted after login. {@code GlobalExceptionHandler} maps it to a 401 response.
 */
public class UserNotFoundException extends RuntimeException {

    /**
     * Creates the exception with a message that is returned to the client.
     *
     * @param message description of the failed lookup
     */
    public UserNotFoundException(String message) {
        super(message);
    }
}
