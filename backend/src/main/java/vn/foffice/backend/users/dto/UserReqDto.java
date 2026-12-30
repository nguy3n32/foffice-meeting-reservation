package vn.foffice.backend.users.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserReqDto(@NotBlank @Size(max=50) String username,
                         @NotBlank @Email @Size(max=100) String email,
                         @NotBlank @Size(max=100) String fullName) {}
