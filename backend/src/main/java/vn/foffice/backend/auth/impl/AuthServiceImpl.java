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
import vn.foffice.backend.common.enums.ErrorStatus;
import vn.foffice.backend.config.exception.BusinessException;
import vn.foffice.backend.users.AppUserRepository;
import vn.foffice.backend.users.entity.AppRole;
import vn.foffice.backend.users.entity.AppUser;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static vn.foffice.backend.common.AppConstant.LOGIN_FAIL_MSG;
import static vn.foffice.backend.config.exception.BusinessException.badRequest;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class AuthServiceImpl implements IAuthService {

    PasswordEncoder passwordEncoder;
    AppUserRepository userRepository;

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
        return "ROLE_%s".formatted(user.getRole().getName());
    }

    private List<String> buildRoles(AppRole role) {
        String rolePrefix = "ROLE_%s";
        return List.of(rolePrefix.formatted(role.getName()));
    }
}
