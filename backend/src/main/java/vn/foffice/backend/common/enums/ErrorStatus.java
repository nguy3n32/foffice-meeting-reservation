package vn.foffice.backend.common.enums;

import lombok.Getter;
import org.springframework.http.HttpStatusCode;

@Getter
public enum ErrorStatus {
    NOT_FOUND(404, "Not Found"),
    BAD_REQUEST(400, "Bad Request"),
    UNAUTHORIZED(401, "Unauthorized"),
    FORBIDDEN(403, "Forbidden"),
    INTERNAL_SERVER_ERROR(500, "Internal Server Error"),
    DATABASE_ERROR(501, "Internal Server Error"),
    ACCEPTED(202, "Accepted"), PRECONDITION_FAILED(412, "Version conflict"), UNPROCESSABLE(422, "Invalid"), PRECONDITION_REQUIRED(428, "Required"), RATE_LIMITED(429, "Rate limited"),
    CONFLICT(409, "Conflict");

    private final int code;
    private final String message;

    ErrorStatus(int code, String defaultMessage) {
        this.code = code;
        this.message = defaultMessage;
    }

    /**
     * Converts the numeric {@code code} to a Spring {@link HttpStatusCode}.
     *
     * @return the corresponding {@link HttpStatusCode}
     */
    public HttpStatusCode getHttpStatusCode() {
        return HttpStatusCode.valueOf(code);
    }
}
