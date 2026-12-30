package vn.foffice.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;

public final class PasswordDtos {
    private PasswordDtos() {}

    public record Initial(@NotBlank String changeToken, @NotBlank String currentPassword, @NotBlank String newPassword) {
        public String toString() { return "Initial[redacted]"; }
    }
    public record Change(@NotBlank String currentPassword, @NotBlank String newPassword) {
        public String toString() { return "Change[redacted]"; }
    }
    public record Result(boolean changePassword, boolean loginRequired) {}
    public record InitialResult(boolean changePassword) {}
}
