package vn.foffice.backend.access;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import vn.foffice.backend.auth.ICredentialSender;
import vn.foffice.backend.auth.impl.CredentialMailWorker;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties={"auth.allowed-origins=https://app.test","auth.cleanup-cron=-","access.mail-initial-delay=3600000"})
@AutoConfigureMockMvc
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class AccessJourneyTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired EntityManager entityManager;
    @Autowired PasswordEncoder encoder;
    @Autowired ObjectMapper json;
    @Autowired CredentialMailWorker worker;
    @MockitoBean ICredentialSender sender;
    final String username = UUID.randomUUID().toString();
    final String email = username + "@example.org";
    final UUID uid = UUID.randomUUID();
    final String password = UUID.randomUUID().toString();
    final Map<String,String> messages = new HashMap<>();
    static final String API = "/api/meeting/v1";
    static final String AUTH = "/api/auth/";

    @BeforeEach void setup() {
        db.sql("""
            INSERT INTO app_users(id,username,email,password,role_id,change_password,created_at,updated_at,created_by,updated_by)
            SELECT ?,?,?,?,id,false,now(),now(),'test','test' FROM app_roles WHERE role_name='USER'
            """).params(uid,username,email,encoder.encode(password)).update();
        doAnswer(call -> {
            messages.put(call.getArgument(1),call.getArgument(2));
            return null;
        }).when(sender).send(anyString(),anyString(),anyString());
    }

    MockHttpServletRequestBuilder command(String path,Object body) {
        return post(path).header("Origin","https://app.test").header("X-Auth-Request","1")
                .header("Idempotency-Key",UUID.randomUUID()).contentType("application/json")
                .content(json.writeValueAsString(body));
    }

    JsonNode call(MockHttpServletRequestBuilder request,int status) throws Exception {
        var result = mvc.perform(request).andExpect(status().is(status)).andReturn().getResponse();
        return json.readTree(result.getContentAsByteArray()).path("data");
    }

    JsonNode login(String raw) throws Exception {
        return call(command(AUTH+"login",Map.of("username",username,"password",raw)),200);
    }

    @Test void recoveryAndMandatoryChange() throws Exception {
        String bearer = "Bearer "+login(password).get("accessToken").asString();
        var request = command(AUTH+"forgot-password",Map.of("email",email));
        var ticket = call(request,202);
        assertThat(call(request,202)).isEqualTo(ticket);
        worker.deliver();
        String code = messages.get("OTP");
        assertThat(code).hasSize(6);
        String id = ticket.get("requestId").asString();
        var confirm = AUTH+"forgot-password/confirm";
        call(command(confirm,Map.of("requestId",id,"code","invalid")),400);
        call(command(confirm,Map.of("requestId",id,"code",code)),202);
        worker.deliver();
        String temporary = messages.get("TEMP_RECOVERY");
        var limited = login(temporary);
        assertThat(limited.has("accessToken")).isFalse();
        assertThat(limited.get("changePassword").asBoolean()).isTrue();
        mvc.perform(get(API+"/me").header("Authorization",bearer)).andExpect(status().isUnauthorized());
        var change = Map.of("changeToken",limited.get("changeToken").asString(),
                "currentPassword",temporary,"newPassword",password);
        call(command(AUTH+"change-initial-password",change),200);
        call(command(AUTH+"change-initial-password",change),401);
        assertThat(login(password).get("accessToken").asString()).isNotBlank();
    }

    @Test void voluntaryChangeRevokesOldBearer() throws Exception {
        String bearer = "Bearer "+login(password).get("accessToken").asString();
        var body = Map.of("currentPassword",password,"newPassword",username);
        call(command(AUTH+"change-password",body).header("Authorization",bearer),200);
        mvc.perform(get(API+"/me").header("Authorization",bearer)).andExpect(status().isUnauthorized());
        assertThat(login(username).get("changePassword").asBoolean()).isFalse();
    }

    UUID building = UUID.randomUUID();
    UUID contract = UUID.randomUUID();
    UUID tenant = UUID.randomUUID();

    void lease() {
        db.sql("INSERT INTO buildings(id,name,zone) VALUES (?,'A','Asia/Ho_Chi_Minh')").param(building).update();
        db.sql("INSERT INTO tenants(id,building_id,name,contact_email) VALUES (?,?,'Customer',?)")
                .params(tenant,building,email).update();
        db.sql("INSERT INTO contracts(id,building_id,tenant_id,number,valid_from) VALUES (?,?,?,'HD01',current_date-1)")
                .params(contract,building,tenant).update();
    }

    String manager() throws Exception {
        lease();
        db.sql("INSERT INTO account_grants VALUES (?,?,'MANAGER')").params(uid,building).update();
        return "Bearer "+login(password).get("accessToken").asString();
    }

    @Test void managerCreatesAndLinksWithinBuilding() throws Exception {
        var bearer = manager();
        String path = API+"/contracts/"+contract+"/accounts";
        var context = call(get(API+"/account-contracts").param("buildingId",building.toString())
                .header("Authorization",bearer),200).get("items").get(0);
        assertThat(context.get("canAdd").asBoolean()).isTrue();
        String name = UUID.randomUUID().toString();
        String address = name+"@example.org";
        var create = command(path,Map.of("username",name,"fullName","Guest","email",address))
                .header("Authorization",bearer).header("If-Match","\"0\"");
        var member = call(create,201);
        assertThat(member.get("changePassword").asBoolean()).isTrue();
        assertThat(member.get("deliveryStatus").asString()).isEqualTo("QUEUED");
        assertThat(call(create,201)).isEqualTo(member);
        worker.deliver();
        var login = call(command(AUTH+"login",Map.of("username",name,"password",messages.get("TEMP_INITIAL"))),200);
        assertThat(login.has("accessToken")).isFalse();
        var accounts = call(get(path).header("Authorization",bearer),200);
        assertThat(accounts.get("items").get(0).get("deliveryStatus").asString()).isEqualTo("SENT");
        var link = Map.of("username",name,"email",address);
        call(command(path+"/link",link).header("Authorization",bearer).header("If-Match","\"0\""),409);
        call(command(path+"/link",link).header("Authorization",bearer).header("If-Match","\"1\""),412);
        call(command(path+"/link",link).header("Authorization",bearer),428);
        call(get(API+"/account-contracts").param("buildingId",UUID.randomUUID().toString())
                .header("Authorization",bearer),404);
    }

    @Test void registrationAndExistingCustomerScope() throws Exception {
        var bearer = manager();
        String name = UUID.randomUUID().toString();
        String address = name+"@example.org";
        String path = API+"/registrations";
        call(command(path,Map.of("username",name,"password",password,"fullName","Customer","email",address,
                "roles",List.of("ADMIN"))),400);
        call(command(path,Map.of("username",name,"password",password,"fullName","Customer","email",address)),201);
        var link = Map.of("username",name,"email",address);
        var member = call(command(API+"/contracts/"+contract+"/accounts/link",link)
                .header("Authorization",bearer).header("If-Match","\"0\""),201);
        assertThat(member.get("changePassword").asBoolean()).isFalse();
        var normal = call(command(AUTH+"login",Map.of("username",name,"password",password)),200);
        var token = "Bearer "+normal.get("accessToken").asString();
        var me = call(get(API+"/me").header("Authorization",token),200);
        assertThat(me.get("scopes").get(0).get("contractIds").get(0).asString()).isEqualTo(contract.toString());
        call(get(API+"/contracts/"+contract+"/accounts").header("Authorization",token),403);
        db.sql("UPDATE contracts SET valid_from=current_date-3, valid_to=current_date-1 WHERE id=?").param(contract).update();
        assertThat(call(get(API+"/me").header("Authorization",token),200).get("scopes").size()).isZero();
        call(command(API+"/contracts/"+contract+"/accounts/link",link)
                .header("Authorization",bearer).header("If-Match","\"0\""),422);
    }

    @Test void accountAdministrationAndLastAdmin() throws Exception {
        lease();
        UUID adminId = db.sql("""
            SELECT u.id FROM app_users u JOIN app_roles r ON u.role_id=r.id
            WHERE r.role_name='ADMIN' AND u.active LIMIT 1
            """).query(UUID.class).single();
        db.sql("UPDATE app_users SET role_id=(SELECT id FROM app_roles WHERE role_name='ADMIN') WHERE id=?")
                .param(uid).update();
        db.sql("UPDATE app_users SET active=false WHERE id=?").param(adminId).update();
        var bearer = "Bearer "+login(password).get("accessToken").asString();
        var query = call(get(API+"/accounts").param("buildingId",building.toString()).param("q",username)
                .header("Authorization",bearer),200);
        assertThat(query.get("total").asInt()).isEqualTo(1);
        var update = put(API+"/accounts/"+uid).header("Authorization",bearer)
                .header("If-Match","\"0\"").header("Idempotency-Key",UUID.randomUUID())
                .contentType("application/json").content("{\"active\":false,\"grants\":[]}");
        mvc.perform(update).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LAST_ADMIN"));
    }

    @Test void blocksAllAuthenticatedRequestsWhenPasswordRequired() throws Exception {
        var bearer = "Bearer "+login(password).get("accessToken").asString();
        db.sql("UPDATE app_users SET change_password=true WHERE id=?").param(uid).update();
        entityManager.clear();
        for (var path: List.of(API+"/me","/api/user",API+"/accounts")) {
            mvc.perform(get(path).header("Authorization",bearer)).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
        }
    }

    @Test void throttlesRecoveryAndHidesUnknownAccounts() throws Exception {
        var body = Map.of("email","absent@example.org");
        call(command(AUTH+"forgot-password",body),202);
        mvc.perform(command(AUTH+"forgot-password",body)).andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
        verifyNoInteractions(sender);
    }

    @Test void openApiDescribesAuthBranchesAndHeaders() throws Exception {
        var result = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn();
        var spec = json.readTree(result.getResponse().getContentAsByteArray());
        assertThat(spec.at("/components/schemas/LoginResponse/properties/data/oneOf").size()).isEqualTo(2);
        var paths = spec.get("paths");
        assertThat(paths.get(AUTH+"forgot-password").at("/post/responses").has("202")).isTrue();
        assertThat(paths.get(AUTH+"change-password").at("/post/parameters").toString()).contains("Idempotency-Key");
        assertThat(paths.get(API+"/contracts/{id}/accounts").at("/post/parameters").toString()).contains("If-Match");
    }

    @Test void failedDeliveryCanOnlyBeReissuedOnce() throws Exception {
        var bearer = manager();
        var path = API+"/contracts/"+contract+"/accounts";
        var member = call(command(path,Map.of("username","mail-test","email","demo@example.org","fullName","Customer"))
                .header("Authorization",bearer).header("If-Match","\"0\""),201);
        db.sql("UPDATE credential_mail SET attempts=2 WHERE member_id=?")
                .param(UUID.fromString(member.get("id").asString())).update();
        doThrow(new IllegalStateException()).when(sender).send(anyString(),anyString(),anyString());
        worker.deliver();
        var retry = path+"/"+member.get("id").asString()+"/reissue-password";
        call(command(retry,Map.of()).header("Authorization",bearer).header("If-Match","\"0\""),412);
        var result = call(command(retry,Map.of()).header("Authorization",bearer).header("If-Match","\"1\""),200);
        assertThat(result.get("deliveryStatus").asString()).isEqualTo("QUEUED");
        call(command(retry,Map.of()).header("Authorization",bearer).header("If-Match","\"2\""),409);
    }

    @Test void rejectsKeyReuseAndRetainsOtherBuildingBoundary() throws Exception {
        var bearer = manager();
        var path = API+"/contracts/"+contract+"/accounts";
        var key = UUID.randomUUID().toString();
        var input = Map.of("username","sample","email","sample@example.org","fullName","Customer");
        var action = post(path).header("Authorization",bearer).header("Idempotency-Key",key)
                .header("If-Match","\"0\"").contentType("application/json");
        call(action.content(json.writeValueAsString(input)),201);
        mvc.perform(action.content(json.writeValueAsString(Map.of("username","changed","email",email,"fullName","Test"))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("KEY_REUSED"));
    }

    @Test void adminCanManageAccountsAndRevokeSessions() throws Exception {
        lease();
        db.sql("UPDATE app_users SET role_id=(SELECT id FROM app_roles WHERE role_name='ADMIN') WHERE id=?")
                .param(uid).update();
        var admin = "Bearer "+login(password).get("accessToken").asString();
        var name = UUID.randomUUID().toString();
        String path = API+"/contracts/"+contract+"/accounts";
        var created = call(command(path,Map.of("username",name,"fullName","Tenant","email",name+"@example.org"))
                .header("Authorization",admin).header("If-Match","\"0\""),201);
        assertThat(created.get("state").asString()).isEqualTo("LINKED");

        String other = UUID.randomUUID().toString();
        var registered = call(command(API+"/registrations",Map.of("username",other,"fullName","Reception",
                "email",other+"@example.org","password",password)),201);
        var login = call(command(AUTH+"login",Map.of("username",other,"password",password)),200);
        var update = put(API+"/accounts/"+registered.get("userId").asString()).header("Authorization",admin)
                .header("If-Match","\"0\"").header("Idempotency-Key",UUID.randomUUID())
                .contentType("application/json").content(json.writeValueAsString(Map.of("active",true,
                        "grants",List.of(Map.of("buildingId",building,"roles",List.of("RECEPTION"))))));
        var saved = call(update,200);
        assertThat(saved.get("version").asInt()).isOne();
        assertThat(saved.get("scopes").toString()).contains("RECEPTION");
        mvc.perform(get(API+"/me").header("Authorization","Bearer "+login.get("accessToken").asString()))
                .andExpect(status().isUnauthorized());
    }

    @Test void refreshCannotBypassPasswordGate() throws Exception {
        var login = mvc.perform(command(AUTH+"login",Map.of("username",username,"password",password)))
                .andExpect(status().isOk()).andReturn().getResponse();
        db.sql("UPDATE app_users SET change_password=true WHERE id=?").param(uid).update();
        entityManager.clear();
        mvc.perform(command(AUTH+"refresh-token",Map.of()).cookie(login.getCookie("refresh_token")))
                .andExpect(status().isForbidden()).andExpect(cookie().maxAge("refresh_token",0))
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
    }

    @Test void passwordErrorsDoNotExposeInputOrChangeCredentials(CapturedOutput logs) throws Exception {
        var bearer = "Bearer "+login(password).get("accessToken").asString();
        for (var current : List.of("incorrect",password)) {
            var res = mvc.perform(command(AUTH+"change-password",Map.of("currentPassword",current,"newPassword",password))
                    .header("Authorization",bearer)).andExpect(status().is(current.equals(password)?422:400)).andReturn();
            assertThat(res.getResponse().getContentAsString()).doesNotContain(password);
            assertThat(logs.getAll()).doesNotContain(password);
        }
        assertThat(login(password).has("accessToken")).isTrue();
    }

    @Test void recoveryExpiresAndDoesNotInvalidateActivePassword() throws Exception {
        var ticket = call(command(AUTH+"forgot-password",Map.of("email",email)),202);
        worker.deliver();
        db.sql("UPDATE credential_challenges SET expires_at=now()-interval '1 hour' WHERE user_id=?").param(uid).update();
        var confirm = Map.of("requestId",ticket.get("requestId").asString(),"code",messages.get("OTP"));
        call(command(AUTH+"forgot-password/confirm",confirm),400);
        assertThat(login(password).has("accessToken")).isTrue();
    }

    @Test void restrictedLoginCannotRefreshAndExpiredChangeTokenCannotBeUsed() throws Exception {
        db.sql("UPDATE app_users SET change_password=true WHERE id=?").param(uid).update();
        var response = mvc.perform(command(AUTH+"login",Map.of("username",username,"password",password)))
                .andExpect(status().isOk()).andExpect(cookie().maxAge("refresh_token",0))
                .andExpect(jsonPath("$.data.accessToken").doesNotExist()).andReturn();
        String token = json.readTree(response.getResponse().getContentAsByteArray()).at("/data/changeToken").asString();
        assertThat(db.sql("SELECT count(*) FROM refresh_tokens WHERE user_id=?").param(uid).query(Long.class).single()).isZero();
        db.sql("UPDATE credential_challenges SET expires_at=now()-interval '1 hour' WHERE user_id=?").param(uid).update();
        call(command(AUTH+"change-initial-password",Map.of("changeToken",token,"currentPassword",password,
                "newPassword",username)),401);
        mvc.perform(command(AUTH+"change-password",Map.of("currentPassword",password,"newPassword",username)))
                .andExpect(status().isUnauthorized());
        db.sql("UPDATE app_users SET active=false WHERE id=?").param(uid).update();
        entityManager.clear();
        call(command(AUTH+"login",Map.of("username",username,"password",password)),400);
    }

    @Test void resendAndChangedEmailRejectPreviousCodes() throws Exception {
        var path = AUTH+"forgot-password";
        var body = Map.of("email",email);
        var ticket = call(command(path,body),202);
        assertThat(ticket.has("code")).isFalse();
        worker.deliver();
        var old = Map.of("requestId",ticket.get("requestId").asString(),"code",messages.get("OTP"));
        assertThat(login(password).has("accessToken")).isTrue();
        db.sql("UPDATE access_limits SET window_end=now()-interval '1 minute'").update();
        var second = call(command(path,body),202);
        worker.deliver();
        call(command(path+"/confirm",old),400);
        db.sql("UPDATE app_users SET email=? WHERE id=?").params("changed@example.org",uid).update();
        entityManager.clear();
        call(command(path+"/confirm",Map.of("requestId",second.get("requestId").asString(),
                "code",messages.get("OTP"))),400);
    }

    @Test void sameTenantDoesNotGrantOtherContractsOrBuilding() throws Exception {
        var bearer = manager();
        var second = UUID.randomUUID();
        db.sql("INSERT INTO contracts(id,building_id,tenant_id,number,valid_from) VALUES (?,?,?,'HD02',current_date-1)")
                .params(second,building,tenant).update();
        var other = UUID.randomUUID();
        db.sql("INSERT INTO buildings(id,name,zone) VALUES (?,'B','Asia/Ho_Chi_Minh')").param(other).update();
        db.sql("INSERT INTO contract_members(id,contract_id,user_id) VALUES (?,?,?)")
                .params(UUID.randomUUID(),contract,uid).update();
        var me = call(get(API+"/me").header("Authorization",bearer),200);
        assertThat(me.get("scopes").size()).isOne();
        assertThat(me.get("scopes").get(0).get("contractIds").toString()).contains(contract.toString())
                .doesNotContain(second.toString());
        var list = call(get(API+"/contracts/"+second+"/accounts").header("Authorization",bearer),200);
        assertThat(list.get("total").asInt()).isZero();
        call(get(API+"/account-contracts").param("buildingId",other.toString()).header("Authorization",bearer),404);
        db.sql("UPDATE account_grants SET role='RECEPTION' WHERE user_id=?").param(uid).update();
        call(get(API+"/contracts/"+contract+"/account-context").header("Authorization",bearer),403);
    }

    @Test void expiredMailIsDiscardedWithoutDeliveringSecrets() throws Exception {
        call(command(AUTH+"forgot-password",Map.of("email",email)),202);
        db.sql("UPDATE app_users SET credential_version=credential_version+1 WHERE id=?").param(uid).update();
        worker.deliver();
        verifyNoInteractions(sender);
        assertThat(db.sql("SELECT count(*) FROM credential_mail WHERE user_id=? AND status='CANCELLED' AND ciphertext IS NULL")
                .param(uid).query(Long.class).single()).isOne();
    }

    @Test void retryUsesSameSecretAndWipesItAfterDelivery() throws Exception {
        call(command(AUTH+"forgot-password",Map.of("email",email)),202);
        doThrow(new IllegalStateException()).doNothing().when(sender).send(eq(email),eq("OTP"),anyString());
        worker.deliver();
        db.sql("UPDATE credential_mail SET next_at=now()-interval '1 minute' WHERE user_id=?").param(uid).update();
        worker.deliver();
        var capture = ArgumentCaptor.forClass(String.class);
        verify(sender,times(2)).send(eq(email),eq("OTP"),capture.capture());
        assertThat(capture.getAllValues().get(0)).isEqualTo(capture.getValue());
        assertThat(db.sql("SELECT count(*) FROM credential_mail WHERE user_id=? AND ciphertext IS NOT NULL")
                .param(uid).query(Long.class).single()).isZero();
    }

    @Test void rejectsPasswordOverridesAndTenantIdFromClient() throws Exception {
        var bearer = manager();
        var body = Map.of("username","intruder","email","intruder@example.org","fullName","Guest","password",password);
        call(command(API+"/contracts/"+contract+"/accounts",body).header("Authorization",bearer)
                .header("If-Match","\"0\""),400);
        call(command("/api/user",body).header("Authorization",bearer),400);
        var request = Map.of("username","intruder","email","intruder@example.org","fullName","Guest","tenantId",tenant);
        call(command(API+"/contracts/"+contract+"/accounts",request).header("Authorization",bearer)
                .header("If-Match","\"0\""),400);
    }

    @Test void contractBoundaryUsesBuildingZone() throws Exception {
        var bearer = manager();
        String path = API+"/contracts/"+contract+"/account-context";
        db.sql("""
            UPDATE contracts SET valid_from=(now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date-1,
                valid_to=(now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date WHERE id=?
            """).param(contract).update();
        var expired = call(get(path).header("Authorization",bearer),200);
        assertThat(expired.get("blockedReason").asString()).isEqualTo("CONTRACT_INELIGIBLE");
        db.sql("UPDATE contracts SET valid_from=valid_to,valid_to=valid_to+1 WHERE id=?").param(contract).update();
        assertThat(call(get(path).header("Authorization",bearer),200).get("canAdd").asBoolean()).isTrue();
    }

    @Test void idempotencyKeyIsScopedByActor() throws Exception {
        var manager = manager();
        var data = Map.of("username","alice","email","alice@example.org","fullName","Alice");
        var key = UUID.randomUUID();
        String path = API+"/contracts/"+contract+"/accounts";
        call(post(path).header("Authorization",manager).header("Idempotency-Key",key)
                .header("If-Match","\"0\"").contentType("application/json").content(json.writeValueAsString(data)),201);
        String name = UUID.randomUUID().toString();
        var other = call(command(API+"/registrations",Map.of("username",name,"email",name+"@example.org",
                "fullName","Manager","password",password)),201);
        db.sql("INSERT INTO account_grants VALUES (?,?,'MANAGER')")
                .params(UUID.fromString(other.get("userId").asString()),building).update();
        var login = call(command(AUTH+"login",Map.of("username",name,"password",password)),200);
        var second = post(path).header("Authorization","Bearer "+login.get("accessToken").asString())
                .header("Idempotency-Key",key).header("If-Match","\"0\"").contentType("application/json")
                .content(json.writeValueAsString(Map.of("username","bob","email","bob@example.org","fullName","Bob")));
        assertThat(call(second,201).get("username").asString()).isEqualTo("bob");
    }
}
