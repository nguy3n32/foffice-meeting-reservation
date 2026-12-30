package vn.foffice.backend.access;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

import java.util.List;

public final class Errors {
    private Errors() {}

    public static ErrorResponseException error(int status, String code) {
        var detail = ProblemDetail.forStatusAndDetail(HttpStatus.valueOf(status), code);
        detail.setProperty("code", code);
        detail.setProperty("fields", List.of());
        detail.setProperty("decisionIds", List.of());
        return new ErrorResponseException(HttpStatus.valueOf(status), detail, null);
    }

    public static void check(boolean valid, int status, String code) {
        if (!valid) throw error(status, code);
    }
}
