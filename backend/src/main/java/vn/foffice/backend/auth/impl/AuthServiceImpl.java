package vn.foffice.backend.auth.impl;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSObject;
import com.nimbusds.jose.Payload;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.foffice.backend.auth.IAuthService;
import vn.foffice.backend.auth.ICredentialService;
import vn.foffice.backend.auth.LoginOutcome;
import vn.foffice.backend.auth.RefreshTokenRepository;
import vn.foffice.backend.auth.SessionTokens;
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

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import static java.util.Objects.isNull;
import static vn.foffice.backend.common.AppConstant.LOGIN_FAIL_MSG;
import static vn.foffice.backend.config.exception.BusinessException.badRequest;

@Service
@Slf4j
@Transactional
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class AuthServiceImpl implements IAuthService {

    ICredentialService credentials;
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

    RefreshTokenRepository tokens;
    Clock clock;

    @Override
    public LoginOutcome login(LogInReqDto loginReq) {
        var user = userRepository.idByName(loginReq.username()).flatMap(userRepository::findLockedById)
                .orElseThrow(() -> badRequest(LOGIN_FAIL_MSG));
        if (!user.isActive() || user.getDeletedAt() != null || !passwordEncoder.matches(loginReq.password(), user.getPassword())) {
            throw badRequest(LOGIN_FAIL_MSG);
        }
        if (user.isChangePassword()) return new LoginOutcome.Required(credentials.challenge(user));
        return issue(user);
    }

    @Override
    @Transactional(noRollbackFor = PasswordRequired.class)
    public Optional<SessionTokens> refresh(String raw) {
        return tokens.lockToken(raw).flatMap(token -> {
            if (token.disabled()) {
                // Return normally so the transaction commits even though the controller returns 401.
                if (tokens.recordReuse(token) == 3) {
                    int revoked = tokens.revokeActive(token.userId());
                    log.warn("Refresh token reuse for user {}, revoked {} sessions", token.userId(), revoked);
                }
                return Optional.empty();
            }
            if (!clock.instant().isBefore(token.expiresAt())) return Optional.empty();
            var current = userRepository.findById(token.userId()).orElseThrow();
            if (!current.isActive() || current.getDeletedAt()!=null) {
                tokens.disable(token,"LOCKED");
                return Optional.empty();
            }
            if (current.isChangePassword()) {
                tokens.disable(token,"PASSWORD");
                throw new PasswordRequired();
            }
            tokens.disable(token, "ROTATED");
            return Optional.of(issue(current));
        });
    }

    @Override
    public void logout(String raw) {
        tokens.lockToken(raw).filter(token -> !token.disabled() && clock.instant().isBefore(token.expiresAt()))
                .ifPresent(token -> tokens.disable(token, "LOGOUT"));
    }

    static class PasswordRequired extends RuntimeException {}

    private SessionTokens issue(AppUser user) {
        var login = LogInResDto.builder()
                .username(user.getUsername())
                .fullName(user.getFullName())
                .role(user.getRole().getName())
                .accessToken(generateToken(user))
                .build();
        return tokens.issue(user.getId(), login);
    }

    private String generateToken(AppUser user) {
        JWSHeader jwsHeader = new JWSHeader(JWSAlgorithm.HS512);

        Instant now = clock.instant();
        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .subject(user.getUsername())
                .issuer("nguyennd.top")
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(validDuration)))
                .jwtID(UUID.randomUUID().toString())
                .claim("uid", user.getId().toString())
                .claim("cv", user.getCredentialVersion())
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
