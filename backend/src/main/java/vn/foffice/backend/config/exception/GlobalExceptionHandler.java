package vn.foffice.backend.config.exception;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import vn.foffice.backend.common.enums.ErrorStatus;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Centralized REST exception handler producing RFC 7807 Problem Details.
 *
 * <p>Converts common exceptions into consistent HTTP responses, and exposes a helper
 * to build {@link ProblemDetail} instances with application-specific {@link ErrorStatus}.</p>
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Helper to create a {@link ProblemDetail} with title, message, and optional properties.
     */
    public static ProblemDetail asProblemDetail(ErrorStatus errorStatus,
                                                String title,
                                                String message,
                                                Map<String, Object> properties) {
        message = Optional.ofNullable(message).orElse(errorStatus.getMessage());
        var problemDetail = ProblemDetail.forStatusAndDetail(errorStatus.getHttpStatusCode(), message);
        problemDetail.setTitle(title);
        problemDetail.setProperties(properties);
        return problemDetail;
    }

    /**
     * Handles invalid arguments and returns a 400 Bad Request problem detail.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgumentException(IllegalArgumentException ex) {
        log.warn("IllegalArgumentException: {}", ex.getMessage());
        var response = asProblemDetail(ErrorStatus.BAD_REQUEST,
                "illegalArgument",
                ex.getMessage(), null);
        return ResponseEntity.badRequest().body(response);
    }

    /**
     * Handles uncaught runtime exceptions with a 500 Internal Server Error response.
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ProblemDetail> handleRuntimeException(RuntimeException ex) {
        log.error("RuntimeException: ", ex);
        var response = asProblemDetail(ErrorStatus.INTERNAL_SERVER_ERROR,
                "Lỗi server ",
                ex.getMessage(), null);
        return ResponseEntity.status(500).body(response);
    }

    /**
     * Handles SQL exceptions with a database error response.
     */
    @ExceptionHandler(SQLException.class)
    public ResponseEntity<ProblemDetail> handleSQLException(SQLException ex) {
        log.error("SQLException: ", ex);
        var response = asProblemDetail(ErrorStatus.DATABASE_ERROR,
                "database error",
                ex.getMessage(), null);
        return ResponseEntity.status(500).body(response);
    }


    /**
     * Handles bean validation errors raised during request body binding.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolationException(MethodArgumentNotValidException ex) {
        List<Map<String, Object>> violations = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> Map.of(
                        "field", fe.getField(),
                        "message", Optional.ofNullable(fe.getDefaultMessage()).orElse(""),
                        "rejectedValue", Optional.ofNullable(fe.getRejectedValue()).orElse("")
                ))
                .toList();
        log.warn("{}: {}", (ex.getClass().getSimpleName()), violations);
        var response = asProblemDetail(ErrorStatus.BAD_REQUEST,
                "validation error",
                ex.getMessage(), Map.of("violations", violations)
        );
        return ResponseEntity.badRequest().body(response);
    }

    // --- @Validated trên @RequestParam, @PathVariable,...

    /**
     * Handles parameter-level constraint violations (e.g., @RequestParam, @PathVariable).
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(
            ConstraintViolationException ex
    ) {
        List<Map<String, Object>> violations = ex.getConstraintViolations().stream()
                .map(cv -> Map.of(
                        "field", cv.getPropertyPath().toString(),
                        "message", cv.getMessage(),
                        "invalidValue", cv.getInvalidValue()
                ))
                .toList();
        log.warn("{}: {}", "validation errors", violations);
        ProblemDetail pd = asProblemDetail(
                ErrorStatus.BAD_REQUEST,
                "validation errors",
                ex.getMessage(),
                Map.of("violations", violations)
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(pd);
    }

    /**
     * Pass-through handler for {@link ErrorResponseException} instances.
     */
    @ExceptionHandler(ErrorResponseException.class)
    public ResponseEntity<ProblemDetail> handleErrorResponseException(ErrorResponseException ex) {
        log.error("ErrorResponseException: ", ex);
        return ResponseEntity.status(ex.getStatusCode()).body(ex.getBody());
    }

    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAuthorizationDeniedException(AuthorizationDeniedException ex) {
        log.error("AuthorizationDeniedException: ", ex);
        ProblemDetail pd = asProblemDetail(
                ErrorStatus.FORBIDDEN,
                "Người dùng không có quyền.",
                ex.getMessage(),
                null
        );
        return ResponseEntity.status(ErrorStatus.FORBIDDEN.getHttpStatusCode()).body(pd);
    }
}

