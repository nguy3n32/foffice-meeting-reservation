package vn.foffice.backend.auth.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import vn.foffice.backend.access.AccessProperties;
import vn.foffice.backend.access.CommandRepository;
import vn.foffice.backend.access.SecretService;
import vn.foffice.backend.auth.ICredentialService;
import vn.foffice.backend.auth.IPasswordService;
import vn.foffice.backend.auth.dto.PasswordDtos.Change;
import vn.foffice.backend.auth.dto.PasswordDtos.Initial;
import vn.foffice.backend.auth.dto.PasswordDtos.InitialResult;
import vn.foffice.backend.auth.dto.PasswordDtos.Result;
import vn.foffice.backend.users.AppUserRepository;
import vn.foffice.backend.users.entity.AppUser;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.UUID;

import static vn.foffice.backend.access.Errors.check;
import static vn.foffice.backend.access.Errors.error;

@Service
@RequiredArgsConstructor
public class PasswordServiceImpl implements IPasswordService {
    private final JdbcClient db;
    private final AppUserRepository users;
    private final CommandRepository commands;
    private final SecretService secrets;
    private final Clock clock;
    private final AccessProperties config;
    private final ICredentialService credentials;
    private final PasswordEncoder encoder;

    public InitialResult initial(Initial request) {
        boolean success = commands.run(null,request,200,Boolean.class, () -> {
            String digest = secrets.mac("change:"+request.changeToken());
            var user = db.sql("SELECT user_id FROM credential_challenges WHERE purpose='CHANGE' AND digest=?")
                    .param(digest).query(UUID.class).optional().flatMap(users::findLockedById)
                    .orElseThrow(() -> error(401,"INVALID_CHANGE_TOKEN"));
            var ticket = db.sql("""
                SELECT id FROM credential_challenges WHERE digest=? AND purpose='CHANGE' AND user_id=?
                AND credential_version=? AND expires_at>? AND consumed_at IS NULL AND attempts<? FOR UPDATE
                """).params(digest,user.getId(),user.getCredentialVersion(),Timestamp.from(clock.instant()),
                    config.attempts()).query(UUID.class).optional();
            check(ticket.isPresent() && user.isActive() && user.getDeletedAt()==null
                    && user.isChangePassword(),401,"INVALID_CHANGE_TOKEN");
            if (!encoder.matches(request.currentPassword(),user.getPassword())) {
                db.sql("UPDATE credential_challenges SET attempts=attempts+1 WHERE id=?").param(ticket.get()).update();
                return false;
            }
            save(user,request.newPassword());
            return true;
        });
        check(success,400,"CURRENT_PASSWORD_INVALID");
        return new InitialResult(false);
    }

    public Result change(Jwt jwt, Change request) {
        UUID uid = UUID.fromString(jwt.getClaimAsString("uid"));
        return commands.run(uid,request,200,Result.class, () -> {
            var user = users.findLockedById(uid).orElseThrow(() -> error(401,"UNAUTHORIZED"));
            check(user.isActive() && user.getDeletedAt()==null
                    && user.getCredentialVersion()==((Number)jwt.getClaim("cv")).longValue(),401,"UNAUTHORIZED");
            check(!user.isChangePassword(),403,"PASSWORD_CHANGE_REQUIRED");
            check(encoder.matches(request.currentPassword(),user.getPassword()),400,"CURRENT_PASSWORD_INVALID");
            save(user,request.newPassword());
            return new Result(false,true);
        });
    }

    private void save(AppUser user,String password) {
        check(!encoder.matches(password,user.getPassword()),422,"PASSWORD_UNCHANGED");
        credentials.replace(user,password,false);
        commands.audit(user.getId(),user.getId(),null,"PASSWORD_CHANGED",null);
    }
}
