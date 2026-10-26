package edu.pace.laf.browse;

import java.util.Map;

/** Keep each error with its field so the form can show it in the right place. */
public class SearchValidationException extends RuntimeException {
    private final Map<String, String> fieldErrors;

    public SearchValidationException(Map<String, String> fieldErrors) {
        super("Check the search fields and try again.");
        this.fieldErrors = Map.copyOf(fieldErrors);
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
