package vn.foffice.backend.config.exception;

import lombok.Getter;
import org.springframework.web.ErrorResponseException;
import vn.foffice.backend.common.enums.ErrorStatus;

import java.util.Map;

import static vn.foffice.backend.config.exception.GlobalExceptionHandler.asProblemDetail;

/**
 * Domain-specific exception type used to signal business rule violations.
 *
 * <p>Wraps a Spring {@link ErrorResponseException} with an {@link ErrorStatus}
 * and a standardized {@code ProblemDetail} payload.</p>
 */
@Getter
public class BusinessException extends ErrorResponseException {

    /**
     * Creates a new business exception with additional properties.
     *
     * @param errorStatus the high-level error status
     * @param message     the human-readable message
     * @param properties  optional additional properties for the problem detail
     */
    public BusinessException(ErrorStatus errorStatus, String message, Map<String, Object> properties) {
        super(errorStatus.getHttpStatusCode(), asProblemDetail(errorStatus, "business error", message, properties), null);
    }

    /**
     * Creates a new business exception without additional properties.
     */
    public BusinessException(ErrorStatus errorStatus, String message) {
        super(errorStatus.getHttpStatusCode(), asProblemDetail(errorStatus, "business error", message, null), null);
    }

    /**
     * Factory method for a 400 Bad Request business exception.
     */
    public static BusinessException badRequest(String message) {
        return new BusinessException(ErrorStatus.BAD_REQUEST, message, null);
    }

    /**
     * Factory method for a 404 Not Found business exception.
     */
    public static BusinessException notFound(String message) {
        return new BusinessException(ErrorStatus.NOT_FOUND, message, null);
    }

    /**
     * Factory method for a 409 Conflict business exception.
     */
    public static BusinessException conflict(String message) {
        return new BusinessException(ErrorStatus.CONFLICT, message, null);
    }

    /**
     * Factory method for a 403 Forbidden business exception.
     */
    public static BusinessException forbidden(String message) {
        return new BusinessException(ErrorStatus.FORBIDDEN, message, null);
    }

    /**
     * Factory method for a 500 Internal Server Error business exception.
     */
    public static BusinessException internalServerError(String message) {
        return new BusinessException(ErrorStatus.INTERNAL_SERVER_ERROR, message, null);
    }
}
