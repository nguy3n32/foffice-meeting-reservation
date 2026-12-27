package vn.foffice.backend.users;

import vn.foffice.backend.abstraction.BaseRepository;
import vn.foffice.backend.users.entity.AppRole;

import java.util.Optional;

public interface AppRoleRepository extends BaseRepository<AppRole> {
    Optional<AppRole> findByName(String roleName);
}
