package vn.foffice.backend.auth;

import vn.foffice.backend.auth.dto.LogInResDto;

import java.time.Instant;

public record SessionTokens(LogInResDto login, String refreshToken, Instant expiresAt) implements LoginOutcome {
    @Override
    public String toString() {
        return "SessionTokens[redacted]";
    }
}
