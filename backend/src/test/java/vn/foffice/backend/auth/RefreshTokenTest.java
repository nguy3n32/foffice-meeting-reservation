package vn.foffice.backend.auth;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"auth.allowed-origins=https://app.test", "auth.cleanup-cron=-", "jwt.refreshable-duration=3600"})
@AutoConfigureMockMvc
class RefreshTokenTest {
    private static final String COOKIE = "refresh_token";
    private static final String ORIGIN = "https://app.test";
    private static final String REFRESH = "/api/auth/refresh-token";
    private final String alice = UUID.randomUUID().toString();
    private final String bob = UUID.randomUUID().toString();

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;
    @Autowired PasswordEncoder encoder;
    @Autowired RefreshTokenCleanup cleanup;

    @MockitoBean Clock clock;
    @Autowired IAuthService auth;
    private final Instant start = Instant.parse("2026-01-01T00:00:00Z");

    @BeforeEach
    void freezeClock() {
        when(clock.instant()).thenReturn(start);
    }

    @AfterEach
    void removeFixtures() {
        jdbc.sql("DELETE FROM app_users WHERE username IN (?, ?)").params(alice, bob).update();
    }

    private MockHttpServletRequestBuilder request(String path) {
        return post(path).header("Origin", ORIGIN).header("X-Auth-Request", "1");
    }

    private Cookie login(String name) throws Exception {
        jdbc.sql("""
                INSERT INTO app_users(id, username, password, role_id, change_password,
                    created_at, updated_at, created_by, updated_by)
                SELECT ?, ?, ?, id, false, now(), now(), 'test', 'test' FROM app_roles
                WHERE role_name = 'USER' AND NOT EXISTS (SELECT 1 FROM app_users WHERE username = ?)
                LIMIT 1
                """).params(UUID.randomUUID(), name, encoder.encode("test"), name).update();
        return mvc.perform(request("/api/auth/login").contentType("application/json")
                        .content("{\"username\":\"" + name + "\",\"password\":\"test\"}"))
                .andExpect(status().isOk()).andExpect(cookie().httpOnly(COOKIE, true))
                .andExpect(cookie().secure(COOKIE, true)).andExpect(cookie().path(COOKIE, "/api/auth"))
                .andExpect(cookie().sameSite(COOKIE, "Strict"))
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn().getResponse().getCookie(COOKIE);
    }

    private ResultActions refresh(Cookie cookie) throws Exception {
        return mvc.perform(request(REFRESH).cookie(cookie));
    }

    @Test
    void thirdReuseRevokesOnlyThisUsersSessionsOnce() throws Exception {
        Cookie first = login(alice);
        Cookie other = login(alice);
        Cookie independent = login(bob);
        Cookie next = refresh(first).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
                .andReturn().getResponse().getCookie(COOKIE);
        assertThat(next.getValue()).isNotEqualTo(first.getValue());
        for (int i = 1; i <= 3; i++) {
            refresh(first).andExpect(status().isUnauthorized()).andExpect(header().doesNotExist("Set-Cookie"));
            assertThat(jdbc.sql("""
                    SELECT count(*) FROM refresh_tokens t JOIN app_users u ON t.user_id=u.id
                    WHERE username=? AND disabled_at IS NULL
                    """).param(alice).query(Integer.class).single()).isEqualTo(i == 3 ? 0 : 2);
        }
        refresh(next).andExpect(status().isUnauthorized());
        refresh(other).andExpect(status().isUnauthorized());
        refresh(independent).andExpect(status().isOk());
        Cookie recent = login(alice);
        refresh(first).andExpect(status().isUnauthorized());
        refresh(recent).andExpect(status().isOk());
    }

    @Test
    void logoutIsIdempotentAndLimitedToCurrentSession() throws Exception {
        Cookie first = login(alice);
        Cookie second = login(alice);
        for (int i = 0; i < 4; i++) {
            mvc.perform(request("/api/auth/logout").cookie(first))
                    .andExpect(status().isNoContent()).andExpect(cookie().maxAge(COOKIE, 0));
        }
        refresh(first).andExpect(status().isUnauthorized());
        refresh(second).andExpect(status().isOk());
    }

    @Test
    void enforcesOriginAndHeaderBeforeReadingCookies() throws Exception {
        mvc.perform(post(REFRESH).header("Origin", ORIGIN)).andExpect(status().isForbidden());
        mvc.perform(post(REFRESH).header("X-Auth-Request", "1")).andExpect(status().isForbidden());
        mvc.perform(post(REFRESH).header("Origin", "https://other.test").header("X-Auth-Request", "1"))
                .andExpect(status().isForbidden());
        mvc.perform(options(REFRESH).header("Origin", ORIGIN).header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "X-Auth-Request"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Credentials", "true"));
        mvc.perform(request(REFRESH)).andExpect(status().isUnauthorized());
        refresh(new Cookie(COOKIE, "invalid")).andExpect(status().isUnauthorized());
    }

    @Test
    void concurrentRequestsRotateOnlyOnce() throws Exception {
        Cookie first = login(alice);
        var barrier = new CyclicBarrier(2);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Callable<Integer> attempt = () -> {
                barrier.await();
                return refresh(first).andReturn().getResponse().getStatus();
            };
            var one = executor.submit(attempt);
            var two = executor.submit(attempt);
            assertThat(List.of(one.get(), two.get())).containsExactlyInAnyOrder(200, 401);
        }
    }

    @Test
    void rotationCannotLeaveAnActiveSessionAfterConcurrentRevocation() throws Exception {
        Cookie stolen = login(alice);
        Cookie active = login(alice);
        mvc.perform(request("/api/auth/logout").cookie(stolen)).andExpect(status().isNoContent());
        refresh(stolen).andExpect(status().isUnauthorized());
        refresh(stolen).andExpect(status().isUnauthorized());
        var barrier = new CyclicBarrier(2);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var revoke = executor.submit(() -> {
                barrier.await();
                return refresh(stolen).andReturn().getResponse().getStatus();
            });
            var rotate = executor.submit(() -> {
                barrier.await();
                return refresh(active).andReturn().getResponse().getStatus();
            });
            assertThat(revoke.get()).isEqualTo(401);
            assertThat(rotate.get()).isIn(200, 401);
        }
        assertThat(jdbc.sql("""
                SELECT count(*) FROM refresh_tokens t JOIN app_users u ON t.user_id=u.id
                WHERE username=? AND disabled_at IS NULL
                """).param(alice).query(Integer.class).single()).isZero();
    }

    @Test
    void refreshReloadsRoleEvenWithExpiredBearerHeader() throws Exception {
        Cookie first = login(alice);
        jdbc.sql("""
                UPDATE app_users SET role_id = (SELECT id FROM app_roles WHERE role_name='ADMIN' LIMIT 1)
                WHERE username = ?
                """).param(alice).update();
        mvc.perform(request(REFRESH).cookie(first).header("Authorization", "Bearer expired"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.role").value("ADMIN"));
    }

    @Test
    @Transactional
    void keepsExpiredTokensUntilTwoMoreLifetimesPass() throws Exception {
        Cookie first = login(alice);
        String where = " WHERE user_id = (SELECT id FROM app_users WHERE username = ?)";
        when(clock.instant()).thenReturn(start.plusSeconds(3600));
        refresh(first).andExpect(status().isUnauthorized());
        when(clock.instant()).thenReturn(start.plusSeconds(10799));
        cleanup.purge();
        assertThat(jdbc.sql("SELECT count(*) FROM refresh_tokens" + where).param(alice).query(Integer.class).single())
                .isOne();
        when(clock.instant()).thenReturn(start.plusSeconds(10800));
        cleanup.purge();
        assertThat(jdbc.sql("SELECT count(*) FROM refresh_tokens" + where).param(alice).query(Integer.class).single())
                .isZero();
    }

    @Test
    void signingFailureRollsBackRotation() throws Exception {
        Cookie first = login(alice);
        Object key = ReflectionTestUtils.getField(auth, "signerKey");
        try {
            ReflectionTestUtils.setField(auth, "signerKey", "short");
            refresh(first).andExpect(status().isInternalServerError());
        } finally {
            ReflectionTestUtils.setField(auth, "signerKey", key);
        }
        when(clock.instant()).thenReturn(start.plusSeconds(3599));
        refresh(first).andExpect(status().isOk());
    }
}
