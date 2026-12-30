package vn.foffice.backend.access;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.UUID;
import java.util.function.Supplier;

import static vn.foffice.backend.access.Errors.check;

@Repository
@RequiredArgsConstructor
public class CommandRepository {
    private final JdbcClient db;
    private final TransactionTemplate tx;
    private final HttpServletRequest request;
    private final ObjectMapper json;
    private final SecretService secrets;
    private final AccessProperties config;
    private final Clock clock;

    public void version(long current) {
        String value = request.getHeader("If-Match");
        check(value != null,428,"PRECONDITION_REQUIRED");
        check(value.matches("\"[0-9]+\""),400,"INVALID_INPUT");
        check(value.equals("\"" + current + "\""),412,"VERSION_CONFLICT");
    }

    private UUID key() {
        String raw = request.getHeader("Idempotency-Key");
        check(raw != null && raw.length()==36,400,"INVALID_INPUT");
        return UUID.fromString(raw);
    }

    public <T> T run(UUID actor, Object body, int status, Class<T> type, Supplier<T> action) {
        UUID id = key();
        String scope = actor + ":" + request.getMethod() + ":" + request.getRequestURI();
        String fingerprint = secrets.mac("command:" + request.getHeader("If-Match") + ":" + json.writeValueAsString(body));
        return tx.execute(transaction -> {
            int inserted = db.sql("""
                INSERT INTO access_commands(scope,key,fingerprint,expires_at)
                VALUES (?,?,?,?) ON CONFLICT DO NOTHING
                """).params(scope,id,fingerprint,Timestamp.from(clock.instant().plusSeconds(config.retentionSeconds()))).update();
            if (inserted == 0) {
                var row = db.sql("SELECT * FROM access_commands WHERE scope=? AND key=? FOR UPDATE")
                        .params(scope,id).query().singleRow();
                check(fingerprint.equals(row.get("fingerprint")),409,"KEY_REUSED");
                return json.readValue((String) row.get("result_json"),type);
            }
            T result = action.get();
            db.sql("UPDATE access_commands SET result_json=?,http_status=? WHERE scope=? AND key=?")
                    .params(json.writeValueAsString(result),Boolean.FALSE.equals(result) ? 400 : status,scope,id).update();
            return result;
        });
    }

    public void audit(UUID actor, UUID target, UUID building, String action, String changes) {
        db.sql("""
            INSERT INTO access_audit(id,actor_id,target_id,building_id,action,request_id,outcome,at,changes)
            VALUES (?,?,?,?,?,?,'SUCCESS',?,?)
            """).params(UUID.randomUUID(),actor,target,building,action,key(),Timestamp.from(clock.instant()),changes).update();
    }

    @Scheduled(cron="${auth.cleanup-cron}",zone="Asia/Ho_Chi_Minh")
    public void cleanup() {
        db.sql("DELETE FROM access_commands WHERE expires_at < now()").update();
        db.sql("DELETE FROM access_limits WHERE window_end < now()").update();
        db.sql("DELETE FROM credential_challenges WHERE expires_at < now()").update();
    }
}
