package vn.foffice.backend.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class RecoveryDtos {
    private RecoveryDtos() {}
    public record Request(@NotBlank @Email @Size(max=100) String email) {}
    public record Ticket(UUID requestId, Instant expiresAt, int resendAfterSeconds) {}
    public record Confirm(@NotNull UUID requestId, @NotBlank @Size(max=12) String code) {
        public String toString() { return "Confirm[redacted]"; }
    }
    public record Result(String deliveryStatus, boolean changePassword, boolean loginRequired) {}
}
