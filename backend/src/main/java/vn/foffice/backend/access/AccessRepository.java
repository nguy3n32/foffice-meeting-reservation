package vn.foffice.backend.access;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import vn.foffice.backend.access.dto.AccessDtos.Context;
import vn.foffice.backend.access.dto.AccessDtos.Member;
import vn.foffice.backend.access.dto.AccessDtos.Scope;
import vn.foffice.backend.access.dto.PageResDto;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import static vn.foffice.backend.access.Errors.check;
import static vn.foffice.backend.access.Errors.error;

@Repository
@RequiredArgsConstructor
public class AccessRepository {
    private final JdbcClient db;
    private final Clock clock;
    private final ObjectProvider<ISaleCatalog> sales;
    private static final String CONTEXT = """
        SELECT c.*,t.name tenant_name,t.contact_email,t.active tenant_active,b.zone FROM contracts c
        JOIN tenants t ON t.id=c.tenant_id JOIN buildings b ON b.id=c.building_id
        """;
    private static final String MEMBERS = """
        SELECT m.*,u.full_name,u.username,u.email,u.active AND u.deleted_at IS NULL AS account_active,u.change_password,
        (SELECT status FROM credential_mail WHERE member_id=m.id AND credential_version=u.credential_version
          ORDER BY created_at DESC LIMIT 1) delivery_status
        FROM contract_members m JOIN app_users u ON u.id=m.user_id
        """;

    public boolean admin(UUID user) {
        return db.sql("""
            SELECT EXISTS(SELECT 1 FROM app_users u JOIN app_roles r ON r.id=u.role_id
            WHERE u.id=? AND r.role_name='ADMIN' AND u.active AND u.deleted_at IS NULL)
            """).param(user).query(Boolean.class).single();
    }

    public void authorize(UUID actor, UUID building,boolean reception) {
        if (admin(actor)) return;
        var grants = db.sql("""
            SELECT g.building_id FROM account_grants g JOIN app_users u ON g.user_id=u.id
            WHERE g.user_id=? AND u.active AND u.deleted_at IS NULL AND (g.role='MANAGER' OR ?)
            """).params(actor,reception).query(UUID.class).list();
        check(!grants.isEmpty(),403,"FORBIDDEN");
        check(grants.contains(building),404,"NOT_FOUND");
    }

    private RowMapper<Context> contexts() {
        return (r,n) -> {
            var start = r.getObject("valid_from",LocalDate.class);
            var end = r.getObject("valid_to",LocalDate.class);
            var today = LocalDate.ofInstant(clock.instant(),ZoneId.of(r.getString("zone")));
            boolean active = r.getBoolean("active");
            String reason = !r.getBoolean("tenant_active") ? "TENANT_INACTIVE" :
                    !active || today.isBefore(start) || end!=null && !today.isBefore(end) ? "CONTRACT_INELIGIBLE" : null;
            return new Context(r.getObject("id",UUID.class),r.getLong("version"),r.getObject("building_id",UUID.class),
                    r.getString("number"),r.getObject("tenant_id",UUID.class),r.getString("tenant_name"),
                    r.getString("contact_email"),start,end,active,reason==null,reason);
        };
    }

    public List<Scope> scopes(UUID user) {
        boolean admin = admin(user);
        Set<UUID> open = sales.getIfAvailable(() -> Set::of).openBuildings();
        var grants = db.sql("SELECT building_id,role FROM account_grants WHERE user_id=?").param(user).query().listOfRows();
        var contracts = db.sql(CONTEXT+" JOIN contract_members m ON m.contract_id=c.id WHERE m.user_id=? ORDER BY c.id")
                .param(user).query(contexts()).list();
        return db.sql("SELECT * FROM buildings ORDER BY id").query((r,n) -> {
            UUID id = r.getObject("id",UUID.class);
            Set<String> roles = new TreeSet<>();
            if (admin) roles.add("ADMIN");
            if (open.contains(id)) roles.add("EXTERNAL");
            for (var grant: grants) if (id.equals(grant.get("building_id"))) roles.add((String)grant.get("role"));
            var ids = contracts.stream().filter(c -> c.buildingId().equals(id) && c.canAdd()).map(Context::id).toList();
            if (!ids.isEmpty()) roles.add("TENANT");
            return new Scope(id,r.getString("name"),r.getString("zone"),roles,ids);
        }).list().stream().filter(s -> !s.roles().isEmpty()).toList();
    }

    public Context context(UUID actor,UUID id,boolean lock) {
        var row = db.sql(CONTEXT+" WHERE c.id=?"+(lock ? " FOR UPDATE OF c FOR SHARE OF t" : ""))
                .param(id).query(contexts()).optional().orElseThrow(() -> error(404,"NOT_FOUND"));
        authorize(actor,row.buildingId(),false);
        return row;
    }

    public PageResDto<Context> search(UUID actor,UUID building,String number,int page,int size) {
        authorize(actor,building,false);
        long offset = PageResDto.offset(page,size);
        String filter = " WHERE c.building_id=? AND (?='' OR c.number=?)";
        long total = db.sql("SELECT count(*) FROM contracts c"+filter).params(building,number,number).query(Long.class).single();
        var rows = db.sql(CONTEXT+filter+" ORDER BY c.created_at DESC,c.id LIMIT ? OFFSET ?")
                .params(building,number,number,size,offset).query(contexts()).list();
        return new PageResDto<>(rows,page,size,total);
    }

    private static final RowMapper<Member> MEMBER = (r,n) -> new Member(r.getObject("id",UUID.class),
            r.getLong("version"),r.getObject("contract_id",UUID.class),r.getObject("user_id",UUID.class),
            r.getString("full_name"),r.getString("username"),r.getString("email"),"LINKED",r.getBoolean("account_active"),
            r.getBoolean("change_password"),r.getTimestamp("created_at").toInstant(),r.getString("delivery_status"));

    public Member member(UUID contract,UUID id,boolean lock) {
        return db.sql(MEMBERS+" WHERE m.id=? AND m.contract_id=?"+(lock?" FOR UPDATE OF m":""))
                .params(id,contract).query(MEMBER).optional().orElseThrow(() -> error(404,"NOT_FOUND"));
    }

    public PageResDto<Member> members(UUID actor,UUID contract,int page,int size) {
        context(actor,contract,false);
        long offset = PageResDto.offset(page,size);
        var rows = db.sql(MEMBERS+" WHERE m.contract_id=? ORDER BY m.created_at DESC,m.id LIMIT ? OFFSET ?")
                .params(contract,size,offset).query(MEMBER).list();
        var total = db.sql("SELECT count(*) FROM contract_members WHERE contract_id=?").param(contract).query(Long.class).single();
        return new PageResDto<>(rows,page,size,total);
    }
}
