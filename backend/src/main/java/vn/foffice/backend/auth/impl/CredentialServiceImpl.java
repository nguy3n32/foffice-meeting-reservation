package vn.foffice.backend.auth.impl;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.foffice.backend.access.AccessProperties;
import vn.foffice.backend.access.SecretService;
import vn.foffice.backend.auth.ICredentialService;
import vn.foffice.backend.auth.RefreshTokenRepository;
import vn.foffice.backend.auth.dto.ChangeRequiredDto;
import vn.foffice.backend.users.entity.AppUser;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.UUID;

import static vn.foffice.backend.access.Errors.check;

@Service
@Transactional
@RequiredArgsConstructor
public class CredentialServiceImpl implements ICredentialService {
    private final SecretService secrets;
    private final JdbcClient db;
    private final Clock clock;
    private final AccessProperties config;
    private final PasswordEncoder encoder;
    private final RefreshTokenRepository tokens;
    private final EntityManager entities;

    public void validate(String raw) {
        check(raw != null && !raw.isBlank() && raw.length() >= config.minLength()
                && raw.getBytes(StandardCharsets.UTF_8).length <= 72,
                422, "PASSWORD_POLICY_VIOLATION");
    }

    public ChangeRequiredDto challenge(AppUser user) {
        var token = secrets.randomToken(32);
        var expires = clock.instant().plusSeconds(config.tokenSeconds());
        db.sql("""
            INSERT INTO credential_challenges(id,user_id,purpose,digest,credential_version,expires_at)
            VALUES (?,?,'CHANGE',?,?,?)
            """).params(UUID.randomUUID(),user.getId(),secrets.mac("change:"+token),
                    user.getCredentialVersion(),Timestamp.from(expires)).update();
        return new ChangeRequiredDto(true, token, expires);
    }

    public void temporary(AppUser user, UUID member, String kind) {
        String raw = secrets.randomToken(Math.max(18,config.minLength()));
        replace(user,raw,true);
        queue(user,member,null,kind,raw);
    }

    public void replace(AppUser user, String raw, boolean temporary) {
        validate(raw);
        user.setPassword(encoder.encode(raw));
        user.setChangePassword(temporary);
        user.setCredentialVersion(user.getCredentialVersion()+1);
        entities.flush();
        tokens.revokeActive(user.getId(),"PASSWORD");
        db.sql("UPDATE credential_challenges SET consumed_at=now() WHERE user_id=? AND consumed_at IS NULL")
                .param(user.getId()).update();
        db.sql("UPDATE credential_mail SET status='CANCELLED',ciphertext=NULL WHERE user_id=? AND status='QUEUED'")
                .param(user.getId()).update();
    }

    public void queue(AppUser user, UUID member, UUID challenge, String kind, String value) {
        UUID id = UUID.randomUUID();
        db.sql("""
            INSERT INTO credential_mail(id,user_id,member_id,challenge_id,credential_version,kind,ciphertext,key_id,status,next_at)
            VALUES (?,?,?,?,?,?,?,'v1','QUEUED',?)
            """).params(id,user.getId(),member,challenge,user.getCredentialVersion(),kind,
                secrets.seal(id,user.getEmail()+"\n"+value),Timestamp.from(clock.instant())).update();
    }
}
