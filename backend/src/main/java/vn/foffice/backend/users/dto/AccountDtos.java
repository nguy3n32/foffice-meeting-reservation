package vn.foffice.backend.users.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import vn.foffice.backend.access.dto.AccessDtos.Scope;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class AccountDtos {
    private AccountDtos() {}
    public record Registration(@NotBlank @Size(max=50) String username, @NotBlank String password,
                               @NotBlank @Email @Size(max=100) String email,@NotBlank @Size(max=100) String fullName) {
        public String toString() { return "Registration[redacted]"; }
    }
    public record Created(UUID userId) {}
    public record Grant(@NotNull UUID buildingId,@NotNull Set<@NotBlank String> roles) {}
    public record Update(@NotNull Boolean active,@NotNull List<@NotNull @Valid Grant> grants) {}
    public record Account(UUID id,long version,String username,String fullName,String email,boolean active,
                          boolean changePassword,List<Scope> scopes) {}
}
