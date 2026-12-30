package vn.foffice.backend.users.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import vn.foffice.backend.access.AccessRepository;
import vn.foffice.backend.access.CommandRepository;
import vn.foffice.backend.access.dto.PageResDto;
import vn.foffice.backend.auth.RefreshTokenRepository;
import vn.foffice.backend.users.AppRoleRepository;
import vn.foffice.backend.users.AppUserRepository;
import vn.foffice.backend.users.IAccountService;
import vn.foffice.backend.users.IUserService;
import vn.foffice.backend.users.dto.AccountDtos.Account;
import vn.foffice.backend.users.dto.AccountDtos.Created;
import vn.foffice.backend.users.dto.AccountDtos.Registration;
import vn.foffice.backend.users.dto.AccountDtos.Update;
import vn.foffice.backend.users.dto.UserReqDto;
import vn.foffice.backend.users.entity.AppUser;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static vn.foffice.backend.access.Errors.check;
import static vn.foffice.backend.access.Errors.error;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements IAccountService {
    private final AppUserRepository users;
    private final AppRoleRepository roles;
    private final IUserService factory;
    private final CommandRepository commands;
    private final AccessRepository access;
    private final RefreshTokenRepository tokens;
    private final JdbcClient db;

    public Created register(Registration input) {
        return commands.run(null,input,201,Created.class,() -> {
            var user = factory.create(new UserReqDto(input.username(),input.email(),input.fullName()),input.password());
            commands.audit(user.getId(),user.getId(),null,"REGISTER",null);
            return new Created(user.getId());
        });
    }

    private Account account(AppUser user,UUID building) {
        var scopes = access.scopes(user.getId()).stream()
                .filter(s -> building==null || s.buildingId().equals(building)).toList();
        return new Account(user.getId(),user.getVersion(),user.getUsername(),user.getFullName(),
                user.getEmail(),user.isActive(),user.isChangePassword(),scopes);
    }

    public PageResDto<Account> search(UUID actor,UUID building,String q,int page,int size) {
        access.authorize(actor,building,true);
        check(!q.isBlank(),400,"INVALID_INPUT");
        long offset = PageResDto.offset(page,size);
        boolean admin = access.admin(actor);
        var ids = db.sql("""
            SELECT id FROM app_users u WHERE deleted_at IS NULL
            AND (lower(trim(username))=lower(?) OR lower(trim(email))=lower(?))
            AND (? OR EXISTS(SELECT 1 FROM account_grants g WHERE g.user_id=u.id AND g.building_id=?)
            OR EXISTS(SELECT 1 FROM contract_members m JOIN contracts c ON c.id=m.contract_id
                WHERE m.user_id=u.id AND c.building_id=?))
            ORDER BY created_at DESC,id
            """).params(q.trim(),q.trim(),admin,building,building).query(UUID.class).list();
        var rows = ids.stream().skip(offset).limit(size).map(id -> account(users.findById(id).orElseThrow(),admin?null:building)).toList();
        return new PageResDto<>(rows,page,size,ids.size());
    }

    public Account update(UUID actor,UUID target,Update input) {
        check(access.admin(actor),403,"FORBIDDEN");
        return commands.run(actor,input,200,Account.class,() -> {
            db.sql("SELECT pg_advisory_xact_lock(813745127)").query().singleRow();
            check(access.admin(actor),403,"FORBIDDEN");
            var user = users.findLockedById(target).filter(u -> u.getDeletedAt()==null)
                    .orElseThrow(() -> error(404,"NOT_FOUND"));
            commands.version(user.getVersion());
            var all = db.sql("SELECT id FROM buildings").query(UUID.class).set();
            var seen = new HashSet<UUID>();
            int adminCount = 0;
            for (var grant : input.grants()) {
                check(all.contains(grant.buildingId()) && seen.add(grant.buildingId())
                        && Set.of("ADMIN","MANAGER","RECEPTION").containsAll(grant.roles()),400,"INVALID_INPUT");
                if (grant.roles().contains("ADMIN")) adminCount++;
            }
            check(adminCount==0 || adminCount==all.size(),400,"INVALID_INPUT");
            boolean admin = adminCount>0;
            if (access.admin(target) && (!input.active() || !admin)) {
                check(db.sql("""
                    SELECT count(*) FROM app_users u JOIN app_roles r ON r.id=u.role_id
                    WHERE r.role_name='ADMIN' AND u.active AND u.deleted_at IS NULL
                    """).query(Long.class).single()>1,409,"LAST_ADMIN");
            }
            String before = account(user,null).scopes()+" active="+user.isActive();
            user.setRole(roles.findByName(admin?"ADMIN":"USER").orElseThrow());
            user.setActive(input.active());
            user.setCredentialVersion(user.getCredentialVersion()+1);
            users.flush();
            tokens.revokeActive(target,"GRANTS");
            db.sql("DELETE FROM account_grants WHERE user_id=?").param(target).update();
            for (var grant: input.grants()) for (var role: grant.roles()) {
                if (!role.equals("ADMIN")) db.sql("INSERT INTO account_grants(user_id,building_id,role) VALUES (?,?,?)")
                        .params(target,grant.buildingId(),role).update();
            }
            commands.audit(actor,target,null,"UPDATE_GRANTS",before+" -> "+input);
            return account(user,null);
        });
    }
}
