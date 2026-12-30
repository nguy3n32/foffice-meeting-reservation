package vn.foffice.backend.access;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;
import vn.foffice.backend.auth.ICredentialSender;
import vn.foffice.backend.auth.impl.CredentialMailWorker;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties={"auth.allowed-origins=https://app.test","auth.cleanup-cron=-","access.mail-initial-delay=3600000"})
@AutoConfigureMockMvc
class AccessConcurrencyTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired PasswordEncoder encoder;
    @Autowired ObjectMapper json;
    @Autowired SecretService secrets;
    @Autowired CredentialMailWorker worker;
    @MockitoBean ICredentialSender sender;
    final String username = UUID.randomUUID().toString();
    final String email = username + "@example.org";
    final String password = UUID.randomUUID().toString();
    final Queue<UUID> keys = new ConcurrentLinkedQueue<>();

    @AfterEach void clean() {
        for (UUID key : keys) {
            db.sql("DELETE FROM access_commands WHERE key=?").param(key).update();
            db.sql("DELETE FROM access_audit WHERE request_id=?").param(key).update();
        }
        db.sql("DELETE FROM app_users WHERE username=?").param(username).update();
        db.sql("DELETE FROM access_limits WHERE bucket_key=?").param(secrets.mac("limit:email:"+email)).update();
    }

    MockHttpServletRequestBuilder request(String path,Object body,UUID key) {
        keys.add(key);
        return post(path).header("Origin","https://app.test").header("X-Auth-Request","1")
                .header("Idempotency-Key",key).contentType("application/json").content(json.writeValueAsString(body));
    }

    List<Integer> race(Supplier<MockHttpServletRequestBuilder> factory) throws Exception {
        var barrier = new CyclicBarrier(2);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Callable<Integer> task = () -> {
                var req = factory.get();
                barrier.await(10,TimeUnit.SECONDS);
                return mvc.perform(req).andReturn().getResponse().getStatus();
            };
            var one = executor.submit(task);
            var two = executor.submit(task);
            return List.of(one.get(20,TimeUnit.SECONDS),two.get(20,TimeUnit.SECONDS));
        }
    }

    @Test void registrationThenConcurrentRecoveryIsExactlyOnce() throws Exception {
        var data = Map.of("username",username,"fullName","Customer","email",email,"password",password);
        UUID key = UUID.randomUUID();
        String path = "/api/meeting/v1/registrations";
        assertThat(race(() -> request(path,data,key))).containsExactly(201,201);
        assertThat(db.sql("SELECT count(*) FROM access_audit WHERE request_id=?").param(key).query(Long.class).single()).isOne();
        mvc.perform(request(path,data,UUID.randomUUID())).andExpect(status().isConflict());
        var upper = new HashMap<>(data);
        upper.put("username",username.toUpperCase(Locale.ROOT));
        mvc.perform(request(path,upper,UUID.randomUUID())).andExpect(status().isConflict());
        var result = mvc.perform(request("/api/auth/forgot-password",Map.of("email",email),UUID.randomUUID()))
                .andExpect(status().isAccepted()).andReturn();
        String ticket = json.readTree(result.getResponse().getContentAsByteArray()).at("/data/requestId").asString();
        var code = ArgumentCaptor.forClass(String.class);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var one = executor.submit(worker::deliver);
            var two = executor.submit(worker::deliver);
            one.get(10,TimeUnit.SECONDS);
            two.get(10,TimeUnit.SECONDS);
        }
        verify(sender).send(eq(email),eq("OTP"),code.capture());
        var confirm = Map.of("requestId",ticket,"code",code.getValue());
        assertThat(race(() -> request("/api/auth/forgot-password/confirm",confirm,UUID.randomUUID())))
                .containsExactlyInAnyOrder(202,400);
        assertThat(db.sql("""
            SELECT count(*) FROM credential_mail m JOIN app_users u ON m.user_id=u.id
            WHERE u.username=? AND m.kind='TEMP_RECOVERY' AND u.change_password
            """).param(username).query(Long.class).single()).isOne();
    }

    @Test void onlyOneChangeConsumesTheToken() throws Exception {
        db.sql("""
            INSERT INTO app_users(id,username,email,password,role_id,change_password,created_at,updated_at,created_by,updated_by)
            SELECT ?,?,?,?,id,true,now(),now(),'test','test' FROM app_roles WHERE role_name='USER'
            """).params(UUID.randomUUID(),username,email,encoder.encode(password)).update();
        var login = mvc.perform(request("/api/auth/login",Map.of("username",username,"password",password),UUID.randomUUID()))
                .andExpect(status().isOk()).andReturn();
        var token = json.readTree(login.getResponse().getContentAsByteArray()).at("/data/changeToken").asString();
        var change = Map.of("changeToken",token,"currentPassword",password,"newPassword",username);
        assertThat(race(() -> request("/api/auth/change-initial-password",change,UUID.randomUUID())))
                .containsExactlyInAnyOrder(200,401);
    }

    @Test void concurrentOldPasswordLoginCannotSurvivePasswordChange() throws Exception {
        var input = Map.of("username",username,"password",password);
        var register = new HashMap<>(input);
        register.put("email",email);
        register.put("fullName","Concurrent Test");
        mvc.perform(request("/api/meeting/v1/registrations",register,UUID.randomUUID())).andExpect(status().isCreated());
        var login = mvc.perform(request("/api/auth/login",input,UUID.randomUUID())).andReturn();
        String bearer = "Bearer "+json.readTree(login.getResponse().getContentAsByteArray()).at("/data/accessToken").asString();
        var barrier = new CyclicBarrier(2);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var again = executor.submit(() -> {
                barrier.await(10,TimeUnit.SECONDS);
                return mvc.perform(request("/api/auth/login",input,UUID.randomUUID())).andReturn().getResponse();
            });
            var change = executor.submit(() -> {
                barrier.await(10,TimeUnit.SECONDS);
                return mvc.perform(request("/api/auth/change-password",Map.of("currentPassword",password,
                        "newPassword",username),UUID.randomUUID()).header("Authorization",bearer))
                        .andReturn().getResponse().getStatus();
            });
            assertThat(change.get(20,TimeUnit.SECONDS)).isEqualTo(200);
            var other = again.get(20,TimeUnit.SECONDS);
            assertThat(other.getStatus()).isIn(200,400);
            if (other.getStatus()==200) {
                var token = json.readTree(other.getContentAsByteArray()).at("/data/accessToken").asString();
                mvc.perform(get("/api/meeting/v1/me").header("Authorization","Bearer "+token)).andExpect(status().isUnauthorized());
            }
        }
        assertThat(db.sql("""
            SELECT count(*) FROM refresh_tokens r JOIN app_users u ON u.id=r.user_id
            WHERE u.username=? AND r.disabled_at IS NULL
            """).param(username).query(Long.class).single()).isZero();
    }
}
