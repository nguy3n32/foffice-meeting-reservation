package vn.foffice.backend.users;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.foffice.backend.abstraction.BaseRepository;
import vn.foffice.backend.users.entity.Permission;
import vn.foffice.backend.users.projection.PermissionProjection;

import java.util.List;
import java.util.UUID;

public interface PermissionRepository extends BaseRepository<Permission> {
    @Query(value = """
    SELECT entityType,
           canView,
           canCreate,
           canEdit,
           canDelete
    FROM user_permission
    WHERE userid = :userId
""", nativeQuery = true)
    List<PermissionProjection> getPermissionsByUserId(@Param("userId") UUID userId);

    @Query(value = """
    SELECT entityType,
           canView,
           canCreate,
           canEdit,
           canDelete
    FROM role_permission
    WHERE roleId = :roleId
""", nativeQuery = true)
    List<PermissionProjection> getPermissionsByRoleId(@Param("roleId") UUID roleId);
}
