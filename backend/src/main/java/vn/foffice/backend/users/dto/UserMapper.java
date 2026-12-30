package vn.foffice.backend.users.dto;

import org.mapstruct.Mapper;
import org.mapstruct.MapperConfig;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import vn.foffice.backend.abstraction.annotation.IgnoreAuditFields;
import vn.foffice.backend.users.entity.AppUser;

@Mapper(componentModel = "spring")
@MapperConfig(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {

    UserResDto toDto(AppUser user);

    @IgnoreAuditFields
    @Mapping(target = "changePassword", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "credentialVersion", ignore = true)
    AppUser toEntity(UserReqDto reqDto);
}
