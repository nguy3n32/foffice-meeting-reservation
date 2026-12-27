package vn.foffice.backend.users.dto;

import org.mapstruct.Mapper;
import org.mapstruct.MapperConfig;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import vn.foffice.backend.users.projection.PermissionProjection;

@Mapper(componentModel = "spring")
@MapperConfig(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PermissionMapper {

    @Mapping(target = "view", source = "canView")
    @Mapping(target = "create", source = "canCreate")
    @Mapping(target = "edit", source = "canEdit")
    @Mapping(target = "delete", source = "canDelete")
    EntityPermission toPermission(PermissionProjection userPermission);
}
