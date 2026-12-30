package vn.foffice.backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.web.ErrorResponseException;
import vn.foffice.backend.access.dto.PageResDto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.foffice.backend.access.Errors.error;

class AccessErrorTest {
    @Test void mapsErrorsAndChecksPage() {
        for (int status : new int[]{400,401,403,412,422,428,429}) {
            var body = error(status, "INVALID_INPUT").getBody();
            assertThat(body.getStatus()).isEqualTo(status);
            assertThat(body.getProperties()).containsKeys("fields","code","decisionIds");
        }
        assertThatThrownBy(() -> PageResDto.offset(0,101)).isInstanceOf(ErrorResponseException.class);
    }
}
