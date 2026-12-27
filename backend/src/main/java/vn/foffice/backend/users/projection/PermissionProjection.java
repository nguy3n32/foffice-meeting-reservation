package vn.foffice.backend.users.projection;

import vn.foffice.backend.common.enums.EntityType;

public interface PermissionProjection {
    EntityType getEntityType();

    boolean getCanView();
    boolean getCanCreate();
    boolean getCanEdit();
    boolean getCanDelete();
}
