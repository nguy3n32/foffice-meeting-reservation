package vn.foffice.backend.users;

import jakarta.persistence.LockModeType;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import vn.foffice.backend.abstraction.BaseRepository;
import vn.foffice.backend.users.entity.AppUser;

import java.util.Optional;
import java.util.UUID;

public interface AppUserRepository extends BaseRepository<AppUser> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AppUser> findLockedById(UUID id);

    @Query("select u.id from AppUser u where lower(trim(u.username))=lower(trim(:name))")
    Optional<UUID> idByName(String name);

    Optional<AppUser> findByUsernameIgnoreCase(@NotNull(message = "username không được để trống")
                                               String username);
}
