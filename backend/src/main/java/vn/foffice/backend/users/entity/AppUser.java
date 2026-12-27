package vn.foffice.backend.users.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.foffice.backend.abstraction.BaseEntity;

import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
@Entity
@Table(name = "app_users")
@FieldDefaults(level = AccessLevel.PRIVATE)
@SuperBuilder
@NoArgsConstructor
public class AppUser extends BaseEntity {
    @Column(name = "username", unique = true, length = 50)
    String username;

    @Column(name = "password")
    String password;

    @Column(name = "email", unique = true, length = 100)
    String email;

    @Column(name = "full_name", length = 100)
    String fullName;

    @Column(name = "deleted_at")
    LocalDateTime deletedAt;

    @Column(name = "change_password", nullable = false)
    boolean changePassword;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id")
    AppRole role;
}
