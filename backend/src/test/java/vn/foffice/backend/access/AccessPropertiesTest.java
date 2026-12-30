package vn.foffice.backend.access;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class AccessPropertiesTest {
    @Test
    void rejectsMissingMalformedAndWrongSizeKeys() {
        assertThatIllegalArgumentException().isThrownBy(() -> properties(null)).withMessageContaining("Missing ACCESS_KEY");
        assertThatIllegalArgumentException().isThrownBy(() -> properties("${ACCESS_KEY}")).withMessageContaining("valid Base64");
        assertThatIllegalArgumentException().isThrownBy(() -> properties("YQ==")).withMessageContaining("exactly 32 bytes");
    }

    @Test
    void bindsEnvironmentKeyDirectly() {
        String key = Base64.getEncoder().encodeToString(new byte[32]);
        var env = new StandardEnvironment();
        env.getPropertySources().addFirst(new SystemEnvironmentPropertySource(
                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, Map.of("ACCESS_KEY", key)));
        assertThat(Binder.get(env).bind("access", AccessProperties.class).get().key()).isEqualTo(key);
    }

    private AccessProperties properties(String key) {
        return new AccessProperties(key, 600, 300, 6, 60, 5, 30, 3, 12, 86400);
    }
}
