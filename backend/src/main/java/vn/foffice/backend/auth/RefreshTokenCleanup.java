package vn.foffice.backend.auth;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Clock;

@Component
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenCleanup {
    private final JdbcClient jdbc;
    private final Clock clock;

    @Scheduled(cron = "${auth.cleanup-cron}", zone = "Asia/Ho_Chi_Minh")
    @Transactional
    public void purge() {
        if (!jdbc.sql("SELECT pg_try_advisory_xact_lock(813745126)").query(Boolean.class).single()) return;
        long start = System.nanoTime();
        Timestamp cutoff = Timestamp.from(clock.instant());
        int total = 0;
        int deleted;
        do {
            deleted = jdbc.sql("""
                    DELETE FROM refresh_tokens WHERE id IN (
                        SELECT id FROM refresh_tokens WHERE purge_at <= ?
                        ORDER BY purge_at LIMIT 1000 FOR UPDATE SKIP LOCKED
                    )
                    """).param(cutoff).update();
            total += deleted;
        } while (deleted == 1000);
        log.info("Purged {} refresh tokens in {} ms", total, (System.nanoTime() - start) / 1_000_000);
    }
}
