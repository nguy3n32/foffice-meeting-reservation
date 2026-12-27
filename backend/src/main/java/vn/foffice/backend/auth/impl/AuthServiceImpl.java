package vn.foffice.backend.auth.impl;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import vn.foffice.backend.auth.IAuthService;
import vn.foffice.backend.auth.dto.LogInReqDto;
import vn.foffice.backend.auth.dto.LogInResDto;
import vn.foffice.backend.common.enums.EntityType;
import vn.foffice.backend.common.enums.ErrorStatus;
import vn.foffice.backend.config.exception.BusinessException;
import vn.foffice.backend.users.AppUserRepository;
import vn.foffice.backend.users.PermissionRepository;
import vn.foffice.backend.users.dto.EntityPermission;
import vn.foffice.backend.users.dto.PermissionMapper;
import vn.foffice.backend.users.entity.AppRole;
import vn.foffice.backend.users.entity.AppUser;
import vn.foffice.backend.users.projection.PermissionProjection;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import static java.util.Objects.isNull;
import static vn.foffice.backend.common.AppConstant.LOGIN_FAIL_MSG;
import static vn.foffice.backend.config.exception.BusinessException.badRequest;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class AuthServiceImpl implements IAuthService {

    PasswordEncoder passwordEncoder;
    AppUserRepository userRepository;
    PermissionRepository pmRepository;
    PermissionMapper permissionMapper;

    private static final String SCOPE_FORMAT = "%s:%s";

    @NonFinal
    @Value("${jwt.secret}")
    protected String signerKey;

    @NonFinal
    @Value("${jwt.valid-duration}")
    protected long validDuration;

    @NonFinal
    @Value("${jwt.refreshable-duration}")
    protected long refreshableDuration;

    @Override
    public LogInResDto login(LogInReqDto loginReq) {
        var user = userRepository.findByUsernameIgnoreCase(loginReq.username()).orElseThrow(
                () -> badRequest(LOGIN_FAIL_MSG));

        if (!passwordEncoder.matches(loginReq.password(), user.getPassword())) {
            throw badRequest(LOGIN_FAIL_MSG);
        }

        var token = generateToken(user);

        return LogInResDto.builder()
                .username(user.getUsername())
                .fullName(user.getFullName())
                .role(user.getRole().getName())
                .accessToken(token)
                .build();
    }

    private String generateToken(AppUser user) {
        JWSHeader jwsHeader = new JWSHeader(JWSAlgorithm.HS512);

        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .subject(user.getUsername())
                .issuer("nguyennd.top")
                .issueTime(new Date())
                .expirationTime(new Date(
                        Instant.now().plus(validDuration, ChronoUnit.SECONDS).toEpochMilli()))
                .jwtID(UUID.randomUUID().toString())
                .claim("roles", buildRoles(user.getRole()))
                .claim("scope", buildScope(user))
                .build();

        Payload payload = new Payload(jwtClaimsSet.toJSONObject());

        JWSObject jwsObject = new JWSObject(jwsHeader, payload);

        try {
            jwsObject.sign(new MACSigner(signerKey.getBytes()));
            return jwsObject.serialize();
        } catch (JOSEException e) {
            throw new BusinessException(ErrorStatus.INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }

    private String buildScope(AppUser user) {
        var perms = pmRepository.getPermissionsByUserId(user.getId()).stream().collect(
                Collectors.toMap(
                        PermissionProjection::getEntityType,
                        permissionMapper::toPermission
                )
        );
        List<PermissionProjection> userRolePerms = isNull(user.getRole()) ? List.of() :
                pmRepository.getPermissionsByRoleId(user.getRole().getId());
        userRolePerms.forEach(userRolePerm -> {
            if (!perms.containsKey(userRolePerm.getEntityType())) {
                perms.put(userRolePerm.getEntityType(), permissionMapper.toPermission(userRolePerm));
            }
        });
        List<String> scopes = new ArrayList<>();
        perms.forEach((entityType, permission) -> {
           buildEntityScope(entityType, permission, scopes);
        });
        return String.join(" ", scopes);
    }

    private void buildEntityScope(EntityType entityType, EntityPermission permission, List<String> scopes) {
        if (permission.view()) {
            scopes.add(SCOPE_FORMAT.formatted("view", entityType));
        }
        if (permission.edit()) {
            scopes.add(SCOPE_FORMAT.formatted("edit", entityType));
        }
        if (permission.delete()) {
            scopes.add(SCOPE_FORMAT.formatted("delete", entityType));
        }
        if (permission.create()) {
            scopes.add(SCOPE_FORMAT.formatted("create", entityType));
        }
    }

    private List<String> buildRoles(AppRole role) {
        String rolePrefix = "ROLE_%s";
        return List.of(rolePrefix.formatted(role.getName()));
    }
}
