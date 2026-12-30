package vn.foffice.backend.config.jwt;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import javax.crypto.spec.SecretKeySpec;

@Component
public class JwtCustomDecoder implements JwtDecoder {
    private final NimbusJwtDecoder delegate;
    public JwtCustomDecoder(@Value("${jwt.secret}") String secret) {
        delegate = NimbusJwtDecoder.withSecretKey(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),"HmacSHA512"))
                .macAlgorithm(MacAlgorithm.HS512).build();
        delegate.setJwtValidator(JwtValidators.createDefaultWithIssuer("nguyennd.top"));
    }

    public Jwt decode(String token) {
        var jwt = delegate.decode(token);
        if (jwt.getExpiresAt() == null || !jwt.getExpiresAt().isAfter(Instant.now()))
            throw new BadJwtException("Expired token");
        return jwt;
    }
}
