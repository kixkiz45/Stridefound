package edu.pace.laf.browse;

public class ActiveReportNotFoundException extends RuntimeException {
    public ActiveReportNotFoundException() {
        super("This report is no longer available. Refresh Browse to see the active reports.");
    }
}
