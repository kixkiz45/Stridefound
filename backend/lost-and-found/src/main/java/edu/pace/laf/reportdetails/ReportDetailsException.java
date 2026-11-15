package edu.pace.laf.reportdetails;

// Send a clear error and status back to the details page.

public class ReportDetailsException extends RuntimeException {
    private final int status;

    public ReportDetailsException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() { return status; }
}
