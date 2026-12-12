package edu.pace.laf.admin;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import edu.pace.laf.exceptions.ApiError;
import edu.pace.laf.exceptions.UserNotFoundException;

/** Handles admin errors here so other pages keep their own error handling. */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = AdminReportController.class)
public class AdminExceptionHandler {

    @ExceptionHandler(AdminException.class)
    public ResponseEntity<ApiError> adminError(AdminException error) {
        return ResponseEntity.status(error.getStatus()).body(new ApiError(error.getStatus(),
                HttpStatus.valueOf(error.getStatus()).getReasonPhrase(), error.getMessage()));
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiError> expiredSession(UserNotFoundException error) {
        return ResponseEntity.status(401).body(new ApiError(401, "Unauthorized", error.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalidBody(MethodArgumentNotValidException error) {
        Map<String, String> fields = new LinkedHashMap<>();
        error.getBindingResult().getFieldErrors().forEach(f -> fields.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new ApiError(400, "Bad Request", "Validation failed", fields));
    }

    @ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class })
    public ResponseEntity<ApiError> badInput(Exception error) {
        return ResponseEntity.badRequest().body(new ApiError(400, "Bad Request", "Check the request and try again."));
    }
}
