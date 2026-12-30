package vn.foffice.backend.config.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.HandlerMapping;
import vn.foffice.backend.common.enums.ErrorStatus;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static vn.foffice.backend.access.Errors.error;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    public static ProblemDetail asProblemDetail(ErrorStatus status, String title, String message, Map<String,Object> properties) {
        var body = error(status.getCode(), status.name()).getBody();
        body.setTitle(title);
        body.setDetail(message);
        if (properties != null) properties.forEach(body::setProperty);
        return body;
    }

    @ExceptionHandler(ErrorResponseException.class)
    ResponseEntity<ProblemDetail> handle(ErrorResponseException ex, HttpServletRequest request) {
        return ResponseEntity.status(ex.getStatusCode()).headers(ex.getHeaders())
                .body(logged(request, ex, ex.getBody()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalid(MethodArgumentNotValidException ex, HttpServletRequest request) {
        var problem = error(400, "INVALID_INPUT").getBody();
        problem.setProperty("fields", ex.getFieldErrors().stream()
                .map(e -> Map.of("path", e.getField(), "code", "INVALID_INPUT")).toList());
        return logged(request, ex, problem);
    }

    @ExceptionHandler({IllegalArgumentException.class, ConstraintViolationException.class,
            HttpMessageNotReadableException.class,
            ServletRequestBindingException.class,
            TypeMismatchException.class})
    ProblemDetail invalidInput(Exception ex, HttpServletRequest request) {
        return logged(request, ex, error(400, "INVALID_INPUT").getBody());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail denied(AccessDeniedException ex, HttpServletRequest request) {
        return logged(request, ex, error(403, "FORBIDDEN").getBody());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflict(DataIntegrityViolationException ex, HttpServletRequest request) {
        String cause = String.valueOf(ex.getMostSpecificCause().getMessage());
        for (String field : List.of("username", "email")) {
            if (cause.contains("ux_users_" + field) || cause.contains("app_users_" + field + "_key"))
                return logged(request, ex, error(409, field.toUpperCase(Locale.ROOT) + "_TAKEN").getBody());
        }
        return logged(request, ex, error(409, "CONFLICT").getBody());
    }

    @ExceptionHandler(RuntimeException.class)
    ProblemDetail internal(RuntimeException ex, HttpServletRequest request) {
        return logged(request, ex, error(500, "INTERNAL_SERVER_ERROR").getBody());
    }

    private ProblemDetail logged(HttpServletRequest request, Exception ex, ProblemDetail problem) {
        // Use the route template and stack frames only. Exception messages can include credentials or SQL values.
        Object route = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        var properties = problem.getProperties();
        Object code = properties == null ? null : properties.get("code");
        boolean serverError = problem.getStatus() >= 500;
        String diagnostics = "";
        if (serverError) {
            Throwable root = NestedExceptionUtils.getMostSpecificCause(ex);
            diagnostics = " cause=" + root.getClass().getName()
                    + " frames=" + Arrays.stream(root.getStackTrace()).limit(12).toList();
        }
        var event = serverError ? log.atError() : log.atWarn();
        event.log("Request failed method={} route={} status={} code={} exception={}{}",
                request.getMethod(), route == null ? "unmapped" : route, problem.getStatus(),
                code == null ? "UNKNOWN" : code, ex.getClass().getSimpleName(), diagnostics);
        return problem;
    }
}
