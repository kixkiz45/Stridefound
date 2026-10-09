package edu.pace.laf.matching.exceptions;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import edu.pace.laf.exceptions.ApiError;
import edu.pace.laf.matching.MatchController;

/**
 * Maps matching errors to the shared {@link ApiError} body.
 *
 * <p>Scoped to {@link MatchController} and ordered first so these specific answers are used
 * before the application-wide catch-all handler, without editing that shared file.</p>
 */
@RestControllerAdvice(assignableTypes = MatchController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MatchingExceptionHandler {

    @ExceptionHandler(MatchSourceNotFoundException.class)
    public ResponseEntity<ApiError> notFound(MatchSourceNotFoundException ex) {
        return respond(HttpStatus.NOT_FOUND, ex);
    }

    @ExceptionHandler(NotReportOwnerException.class)
    public ResponseEntity<ApiError> notOwner(NotReportOwnerException ex) {
        return respond(HttpStatus.FORBIDDEN, ex);
    }

    @ExceptionHandler(ReportNotActiveException.class)
    public ResponseEntity<ApiError> notActive(ReportNotActiveException ex) {
        return respond(HttpStatus.CONFLICT, ex);
    }

    @ExceptionHandler(NotSignedInException.class)
    public ResponseEntity<ApiError> notSignedIn(NotSignedInException ex) {
        return respond(HttpStatus.UNAUTHORIZED, ex);
    }

    @ExceptionHandler(MatchingUnavailableException.class)
    public ResponseEntity<ApiError> unavailable(MatchingUnavailableException ex) {
        return respond(HttpStatus.SERVICE_UNAVAILABLE, ex);
    }

    private static ResponseEntity<ApiError> respond(HttpStatus status, RuntimeException ex) {
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), status.getReasonPhrase(), ex.getMessage()));
    }
}
