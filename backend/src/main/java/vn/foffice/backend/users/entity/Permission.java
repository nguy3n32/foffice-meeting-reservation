package vn.foffice.backend.users.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.foffice.backend.abstraction.BaseEntity;

import java.util.UUID;

@EqualsAndHashCode(callSuper = true)
@Data
@Entity
@Table(name = "app_users")
@FieldDefaults(level = AccessLevel.PRIVATE)
@SuperBuilder
@NoArgsConstructor
public class Permission extends BaseEntity {
    @Column(name = "user_id")
    UUID userId;

    @Column(name = "role_id")
    UUID roleId;

    @Column(name = "can_view")
    boolean canView;

    @Column(name = "can_create")
    boolean canCreate;

    @Column(name = "can_edit")
    boolean canEdit;

    @Column(name = "can_delete")
    boolean canDelete;
}
