package edu.pace.laf.admin;

/** An admin-review error carrying the HTTP status to send back. */
public class AdminException extends RuntimeException {
    private final int status;

    public AdminException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() { return status; }
}
