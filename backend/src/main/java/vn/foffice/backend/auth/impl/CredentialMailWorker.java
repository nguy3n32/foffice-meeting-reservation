package vn.foffice.backend.auth.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import vn.foffice.backend.access.AccessProperties;
import vn.foffice.backend.access.SecretService;
import vn.foffice.backend.auth.ICredentialSender;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CredentialMailWorker {
    private final JdbcClient db;
    private final ObjectProvider<ICredentialSender> providers;
    private final SecretService secrets;
    private final TransactionTemplate tx;
    private final AccessProperties config;
    private final Clock clock;

    @Scheduled(fixedDelayString="${access.mail-delay:2000}",initialDelayString="${access.mail-initial-delay:5000}")
    public void deliver() {
        var sender = providers.getIfAvailable();
        if (sender == null) return;
        var now = Timestamp.from(clock.instant());
        var result = db.sql("""
            UPDATE credential_mail SET lease_until=cast(? as timestamptz) + interval '2 minutes', attempts=attempts+1
            WHERE id=(SELECT id FROM credential_mail WHERE status='QUEUED' AND next_at<=?
                AND (lease_until IS NULL OR lease_until<?) ORDER BY next_at LIMIT 1 FOR UPDATE SKIP LOCKED)
            RETURNING *
            """).params(now,now,now).query().listOfRows().stream().findFirst();
        if (result.isEmpty()) return;
        var row = result.get();
        var id = (UUID) row.get("id");
        int attempt = (int) row.get("attempts");
        String outcome;
        try {
            var parts = secrets.open(id,(String) row.get("ciphertext")).split("\n",2);
            boolean valid = db.sql("""
                SELECT EXISTS(SELECT 1 FROM credential_mail m JOIN app_users u ON m.user_id=u.id
                LEFT JOIN credential_challenges c ON c.id=m.challenge_id
                WHERE m.id=? AND m.status='QUEUED' AND m.attempts=? AND u.active AND u.deleted_at IS NULL
                AND u.email=? AND u.credential_version=m.credential_version
                AND (m.challenge_id IS NULL OR (c.consumed_at IS NULL AND c.expires_at>?)))
                """).params(id,attempt,parts[0],Timestamp.from(clock.instant())).query(Boolean.class).single();
            if (valid) sender.send(parts[0],(String)row.get("kind"),parts[1]);
            outcome = valid ? "SENT" : "CANCELLED";
        } catch (RuntimeException failure) {
            outcome = attempt >= config.mailAttempts() ? "FAILED" : "QUEUED";
        }
        String status = outcome;
        tx.executeWithoutResult(transaction -> {
            var member = row.get("member_id");
            if (member != null) db.sql("SELECT id FROM contract_members WHERE id=? FOR UPDATE")
                    .param(member).query(UUID.class).single();
            int changed = db.sql("""
                UPDATE credential_mail SET status=?,lease_until=NULL,next_at=?,
                    ciphertext=CASE WHEN ?='QUEUED' THEN ciphertext END
                WHERE id=? AND attempts=? AND status='QUEUED'
                """).params(status,Timestamp.from(clock.instant().plusSeconds(30L*attempt)),status,id,attempt).update();
            if (member != null && changed == 1 && !"QUEUED".equals(status))
                db.sql("UPDATE contract_members SET version=version+1,updated_at=now(),updated_by='system' WHERE id=?")
                        .param(member).update();
        });
    }
}
