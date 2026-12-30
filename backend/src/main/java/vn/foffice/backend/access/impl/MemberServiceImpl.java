package vn.foffice.backend.access.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import vn.foffice.backend.access.AccessRepository;
import vn.foffice.backend.access.CommandRepository;
import vn.foffice.backend.access.IMemberService;
import vn.foffice.backend.access.dto.AccessDtos.Context;
import vn.foffice.backend.access.dto.AccessDtos.Member;
import vn.foffice.backend.access.dto.LinkDto;
import vn.foffice.backend.auth.ICredentialService;
import vn.foffice.backend.users.AppUserRepository;
import vn.foffice.backend.users.IUserService;
import vn.foffice.backend.users.dto.UserReqDto;
import vn.foffice.backend.users.entity.AppUser;

import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import static vn.foffice.backend.access.Errors.check;
import static vn.foffice.backend.access.Errors.error;

@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements IMemberService {
    private final AccessRepository access;
    private final CommandRepository commands;
    private final JdbcClient db;
    private final AppUserRepository users;
    private final IUserService factory;
    private final ICredentialService credentials;

    private Member write(UUID actor,UUID contract,Object body,int status,Function<Context,Member> work) {
        access.context(actor,contract,false);
        return commands.run(actor,body,status,Member.class,() -> {
            var context = access.context(actor,contract,true);
            if (status==201) commands.version(context.version());
            check(context.canAdd(),422,context.blockedReason());
            return work.apply(context);
        });
    }

    private Member add(UUID actor,Context context,AppUser user,boolean initial) {
        UUID member = UUID.randomUUID();
        int count = db.sql("""
            INSERT INTO contract_members(id,contract_id,user_id,created_by,updated_by)
            VALUES (?,?,?,?,?) ON CONFLICT(contract_id,user_id) DO NOTHING
            """).params(member,context.id(),user.getId(),actor.toString(),actor.toString()).update();
        check(count==1,409,"ALREADY_LINKED");
        if (initial) credentials.temporary(user,member,"TEMP_INITIAL");
        commands.audit(actor,user.getId(),context.buildingId(),initial?"CREATE_MEMBER":"LINK_MEMBER",context.id().toString());
        return access.member(context.id(),member,false);
    }

    public Member create(UUID actor,UUID contract,UserReqDto request) {
        return write(actor,contract,request,201,c -> add(actor,c,factory.create(request,null),true));
    }

    public Member link(UUID actor,UUID contract,LinkDto request) {
        return write(actor,contract,request,201,c -> {
            var user = users.idByName(request.username()).flatMap(users::findLockedById)
                    .filter(u -> u.isActive() && u.getDeletedAt()==null && request.email().equalsIgnoreCase(u.getEmail())
                            && "USER".equals(u.getRole().getName()))
                    .orElseThrow(() -> error(422,"ACCOUNT_NOT_ELIGIBLE"));
            check(db.sql("SELECT count(*) FROM account_grants WHERE user_id=?").param(user.getId())
                    .query(Long.class).single()==0,422,"ACCOUNT_NOT_ELIGIBLE");
            return add(actor,c,user,false);
        });
    }

    public Member reissue(UUID actor,UUID contract,UUID member) {
        return write(actor,contract,Map.of(),200,c -> {
            UUID uid = access.member(contract,member,false).userId();
            var user = users.findLockedById(uid).orElseThrow(() -> error(404,"NOT_FOUND"));
            var current = access.member(contract,member,true);
            commands.version(current.version());
            check(current.accountActive() && current.changePassword() && "FAILED".equals(current.deliveryStatus())
                    && "USER".equals(user.getRole().getName()),409,"INVALID_STATE");
            credentials.temporary(user,member,"TEMP_INITIAL");
            db.sql("UPDATE contract_members SET version=version+1,updated_at=now(),updated_by=? WHERE id=?")
                    .params(actor.toString(),member).update();
            commands.audit(actor,uid,c.buildingId(),"REISSUE",member.toString());
            return access.member(contract,member,false);
        });
    }
}
