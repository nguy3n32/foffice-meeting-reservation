package vn.foffice.backend.access;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.Base64;

@ConfigurationProperties("access")
public record AccessProperties(String key, @DefaultValue("600") int tokenSeconds,
        @DefaultValue("300") int otpSeconds, @DefaultValue("6") int digits,
        @DefaultValue("60") int cooldown, @DefaultValue("5") int attempts,
        @DefaultValue("30") int ipLimit, @DefaultValue("3") int mailAttempts,
        @DefaultValue("12") int minLength, @DefaultValue("86400") int retentionSeconds) {
    public AccessProperties {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Missing ACCESS_KEY. Set the environment variable or configure access.key in backend/access-local.properties.");
        }
        int length;
        try {
            length = Base64.getDecoder().decode(key).length;
        } catch (IllegalArgumentException invalid) {
            throw new IllegalArgumentException("ACCESS_KEY must be valid Base64 encoding 32 bytes.");
        }
        if (length != 32) {
            throw new IllegalArgumentException("ACCESS_KEY must decode to exactly 32 bytes.");
        }
        if (tokenSeconds < 1
                || otpSeconds < 1 || digits < 6 || digits > 12 || cooldown < 1 || attempts < 1
                || ipLimit < 1 || mailAttempts < 1 || minLength < 8 || minLength > 48 || retentionSeconds < 1)
            throw new IllegalArgumentException("Invalid access configuration");
    }
    public String toString() { return "AccessProperties[redacted]"; }
}
