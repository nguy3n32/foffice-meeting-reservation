package vn.foffice.backend.abstraction.annotation;

import org.mapstruct.Mapping;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * MapStruct helper annotation to ignore auditing fields during mapping operations.
 *
 * <p>When applied to a mapping method, the following target properties will be ignored:
 * {@code createdAt}, {@code createdBy}, {@code updatedAt}, and {@code updatedBy}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@Mapping(target = "createdAt", ignore = true)
@Mapping(target = "createdBy", ignore = true)
@Mapping(target = "updatedAt", ignore = true)
@Mapping(target = "updatedBy", ignore = true)
@Mapping(target = "deletedAt", ignore = true)
@Mapping(target = "id", ignore = true)
public @interface IgnoreAuditFields {
}
