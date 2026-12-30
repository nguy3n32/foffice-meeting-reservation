package vn.foffice.backend.auth.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import vn.foffice.backend.access.AccessProperties;
import vn.foffice.backend.access.CommandRepository;
import vn.foffice.backend.access.SecretService;
import vn.foffice.backend.auth.ICredentialService;
import vn.foffice.backend.auth.IRecoveryService;
import vn.foffice.backend.auth.dto.RecoveryDtos.Confirm;
import vn.foffice.backend.auth.dto.RecoveryDtos.Request;
import vn.foffice.backend.auth.dto.RecoveryDtos.Result;
import vn.foffice.backend.auth.dto.RecoveryDtos.Ticket;
import vn.foffice.backend.users.AppUserRepository;

import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.Locale;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.US_ASCII;
import static vn.foffice.backend.access.Errors.check;
import static vn.foffice.backend.access.Errors.error;

@Service
@RequiredArgsConstructor
public class RecoveryServiceImpl implements IRecoveryService {
    private final JdbcClient db;
    private final Clock clock;
    private final AccessProperties config;
    private final CommandRepository commands;
    private final AppUserRepository users;
    private final SecretService secrets;
    private final ICredentialService credentials;

    private void limit(String key,int max) {
        Timestamp now = Timestamp.from(clock.instant());
        int hits = db.sql("""
            INSERT INTO access_limits(bucket_key,window_end,hits) VALUES (?,?,1)
            ON CONFLICT(bucket_key) DO UPDATE SET
              hits=CASE WHEN access_limits.window_end<=? THEN 1 ELSE access_limits.hits+1 END,
              window_end=CASE WHEN access_limits.window_end<=? THEN excluded.window_end ELSE access_limits.window_end END
            RETURNING hits
            """).params(secrets.mac("limit:"+key),Timestamp.from(clock.instant().plusSeconds(config.cooldown())),
                    now,now).query(Integer.class).single();
        if (hits>max) {
            var ex = error(429,"RATE_LIMITED");
            ex.getHeaders().set("Retry-After",String.valueOf(config.cooldown()));
            throw ex;
        }
    }

    public Ticket request(Request body,String ip) {
        return commands.run(null,body,202,Ticket.class,() -> {
            String email = body.email().trim().toLowerCase(Locale.ROOT);
            limit("ip:"+ip,config.ipLimit());
            limit("email:"+email,1);
            var ticket = new Ticket(UUID.randomUUID(),clock.instant().plusSeconds(config.otpSeconds()),config.cooldown());
            db.sql("SELECT id FROM app_users WHERE lower(trim(email))=?").param(email)
                    .query(UUID.class).optional().flatMap(users::findLockedById)
                    .filter(u -> u.isActive() && u.getDeletedAt()==null && email.equalsIgnoreCase(u.getEmail()))
                    .ifPresent(user -> {
                        db.sql("UPDATE credential_challenges SET consumed_at=now() WHERE user_id=? AND purpose='RECOVERY' AND consumed_at IS NULL")
                                .param(user.getId()).update();
                        String code = secrets.digits(config.digits());
                        db.sql("""
                            INSERT INTO credential_challenges(id,user_id,purpose,digest,email_key,credential_version,expires_at)
                            VALUES (?,?,'RECOVERY',?,?,?,?)
                            """).params(ticket.requestId(),user.getId(),secrets.mac("otp:"+ticket.requestId()+":"+code),
                                secrets.mac("email:"+user.getEmail()),user.getCredentialVersion(),Timestamp.from(ticket.expiresAt())).update();
                        credentials.queue(user,null,ticket.requestId(),"OTP",code);
                        commands.audit(null,user.getId(),null,"RECOVERY_REQUESTED",null);
                    });
            return ticket;
        });
    }

    public Result confirm(Confirm body,String ip) {
        boolean valid = commands.run(null,body,202,Boolean.class,() -> {
            limit("verify:"+ip,config.ipLimit());
            var account = db.sql("SELECT user_id FROM credential_challenges WHERE id=? AND purpose='RECOVERY'")
                    .param(body.requestId()).query(UUID.class).optional().flatMap(users::findLockedById);
            if (account.isEmpty()) return false;
            var user = account.get();
            if (!user.isActive() || user.getDeletedAt()!=null) return false;
            var digest = db.sql("""
                SELECT digest FROM credential_challenges WHERE id=? AND user_id=? AND email_key=? AND credential_version=?
                AND purpose='RECOVERY' AND consumed_at IS NULL AND expires_at>? AND attempts<? FOR UPDATE
                """).params(body.requestId(),user.getId(),secrets.mac("email:"+user.getEmail()),user.getCredentialVersion(),
                    Timestamp.from(clock.instant()),config.attempts()).query(String.class).optional();
            if (digest.isEmpty()) return false;
            String supplied = secrets.mac("otp:"+body.requestId()+":"+body.code());
            if (!MessageDigest.isEqual(digest.get().getBytes(US_ASCII),supplied.getBytes(US_ASCII))) {
                db.sql("UPDATE credential_challenges SET attempts=attempts+1 WHERE id=?").param(body.requestId()).update();
                return false;
            }
            credentials.temporary(user,null,"TEMP_RECOVERY");
            commands.audit(null,user.getId(),null,"RECOVERY_CONFIRMED",null);
            return true;
        });
        check(valid,400,"INVALID_RECOVERY_CODE");
        return new Result("QUEUED",true,true);
    }
}
