package edu.pace.laf.browse;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import edu.pace.laf.exceptions.ApiError;
import edu.pace.laf.exceptions.UserNotFoundException;

/** Handle Browse errors here without changing the other pages. */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = BrowseController.class)
public class BrowseExceptionHandler {
    // Send the field errors back so the form can show what needs fixing.
    @ExceptionHandler(SearchValidationException.class)
    public ResponseEntity<ApiError> invalidSearch(SearchValidationException error) {
        return ResponseEntity.badRequest().body(new ApiError(400, "Bad Request", error.getMessage(),
                error.getFieldErrors()));
    }

    @ExceptionHandler(ActiveReportNotFoundException.class)
    public ResponseEntity<ApiError> missingReport(ActiveReportNotFoundException error) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(404, "Not Found", error.getMessage()));
    }

    // Ask the user to sign in again if their account is no longer available.
    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiError> expiredSession(UserNotFoundException error) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ApiError(401, "Unauthorized", error.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> invalidId(MethodArgumentTypeMismatchException error) {
        return ResponseEntity.badRequest().body(new ApiError(400, "Bad Request", "Use a valid report number."));
    }
}
