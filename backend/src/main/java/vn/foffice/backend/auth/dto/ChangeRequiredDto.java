package vn.foffice.backend.auth.dto;

import java.time.Instant;

public record ChangeRequiredDto(boolean changePassword, String changeToken, Instant expiresAt) {
    public String toString() { return "ChangeRequiredDto[redacted]"; }
}
