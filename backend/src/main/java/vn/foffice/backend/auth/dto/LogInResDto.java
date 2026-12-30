package vn.foffice.backend.auth.dto;

import lombok.Builder;

@Builder
public record LogInResDto(
        boolean changePassword,
        String accessToken,
        String username,
        String fullName,
        String role
) {
    public String toString() { return "LogInResDto[redacted]"; }
}
