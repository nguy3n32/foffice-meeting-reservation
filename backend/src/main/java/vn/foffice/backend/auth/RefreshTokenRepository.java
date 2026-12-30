package vn.foffice.backend.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import vn.foffice.backend.auth.dto.LogInResDto;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.US_ASCII;

@Repository
public class RefreshTokenRepository {
    private final JdbcClient jdbc;
    private final Clock clock;
    private final long ttl;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenRepository(JdbcClient jdbc, Clock clock, @Value("${jwt.refreshable-duration}") long ttl) {
        if (ttl <= 0) throw new IllegalArgumentException("Refresh duration must be positive");
        this.jdbc = jdbc;
        this.clock = clock;
        this.ttl = ttl;
    }

    public record Token(UUID id, UUID userId, Instant expiresAt, boolean disabled) {}

    public void lockUser(UUID userId) {
        jdbc.sql("SELECT id FROM app_users WHERE id = ? FOR UPDATE")
                .param(userId).query(UUID.class).single();
    }

    public Optional<Token> lockToken(String raw) {
        if (raw == null || !raw.matches("[A-Za-z0-9_-]{43}")) return Optional.empty();
        byte[] hash = digest(raw);
        // Serialize all session changes for this user before locking individual tokens.
        return jdbc.sql("""
                SELECT u.id FROM app_users u JOIN refresh_tokens t ON t.user_id = u.id
                WHERE t.token_hash = ? FOR UPDATE OF u
                """).param(hash).query(UUID.class).optional().flatMap(userId ->
                jdbc.sql("""
                        SELECT id, expires_at, disabled_at FROM refresh_tokens
                        WHERE token_hash = ? AND user_id = ? FOR UPDATE
                        """).params(hash, userId).query((rs, row) -> new Token(
                        rs.getObject("id", UUID.class), userId, rs.getTimestamp("expires_at").toInstant(),
                        rs.getTimestamp("disabled_at") != null)).optional());
    }

    public SessionTokens issue(UUID userId, LogInResDto login) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant issued = clock.instant();
        Instant expires = issued.plusSeconds(ttl);
        jdbc.sql("""
                INSERT INTO refresh_tokens(id, user_id, token_hash, issued_at, expires_at, purge_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """).params(UUID.randomUUID(), userId, digest(raw), Timestamp.from(issued),
                Timestamp.from(expires), Timestamp.from(expires.plusSeconds(2 * ttl))).update();
        return new SessionTokens(login, raw, expires);
    }

    public void disable(Token token, String reason) {
        jdbc.sql("UPDATE refresh_tokens SET disabled_at = ?, disabled_reason = ? WHERE id = ? AND disabled_at IS NULL")
                .params(Timestamp.from(clock.instant()), reason, token.id()).update();
    }

    public long recordReuse(Token token) {
        return jdbc.sql("UPDATE refresh_tokens SET reuse_count = reuse_count + 1 WHERE id = ? RETURNING reuse_count")
                .param(token.id()).query(Long.class).single();
    }

    public int revokeActive(UUID userId) {
        return revokeActive(userId, "REUSE");
    }

    public int revokeActive(UUID userId, String reason) {
        Timestamp now = Timestamp.from(clock.instant());
        return jdbc.sql("""
                UPDATE refresh_tokens SET disabled_at = ?, disabled_reason = ?
                WHERE user_id = ? AND disabled_at IS NULL AND expires_at > ?
                """).params(now, reason, userId, now).update();
    }

    private byte[] digest(String raw) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(raw.getBytes(US_ASCII));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
