package vn.foffice.backend.users;

import jakarta.validation.constraints.NotNull;
import vn.foffice.backend.abstraction.BaseRepository;
import vn.foffice.backend.users.entity.AppUser;

import java.util.Optional;

public interface AppUserRepository extends BaseRepository<AppUser> {

    Optional<AppUser> findByUsernameIgnoreCase(@NotNull(message = "username không được để trống")
                                               String username);
}
