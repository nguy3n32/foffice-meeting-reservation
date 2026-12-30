package vn.foffice.backend.config.exception;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.servlet.HandlerMapping;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.foffice.backend.access.Errors.error;

@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/accounts/private-id");

    @Test
    void logsClientErrorsWithoutSensitiveValues(CapturedOutput output) {
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/accounts/{id}");
        request.setQueryString("token=private-token");
        handler.invalidInput(new IllegalArgumentException("private-password"), request);
        handler.denied(new AccessDeniedException("private-token"), request);
        handler.conflict(new DataIntegrityViolationException("ux_users_email private-email"), request);
        var response = handler.handle(error(422, "PASSWORD_UNCHANGED"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(422);
        assertThat(output.getAll()).contains("WARN", "method=POST route=/accounts/{id}",
                "status=400 code=INVALID_INPUT", "status=403 code=FORBIDDEN",
                "status=409 code=EMAIL_TAKEN", "status=422 code=PASSWORD_UNCHANGED")
                .doesNotContain("private-");
    }

    @Test
    void logsServerFailureWithoutPrintingExceptionMessages(CapturedOutput output) {
        handler.internal(new IllegalStateException("private-secret", new RuntimeException("private-value")), request);
        assertThat(output.getAll()).contains("ERROR", "route=unmapped", "status=500 code=INTERNAL_SERVER_ERROR",
                "exception=IllegalStateException", "java.lang.RuntimeException", "GlobalExceptionHandlerTest.java")
                .doesNotContain("private-");
    }
}
