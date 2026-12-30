package vn.foffice.backend.users.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import vn.foffice.backend.access.AccessRepository;
import vn.foffice.backend.access.CommandRepository;
import vn.foffice.backend.auth.ICredentialService;
import vn.foffice.backend.users.AppRoleRepository;
import vn.foffice.backend.users.AppUserRepository;
import vn.foffice.backend.users.IUserService;
import vn.foffice.backend.users.dto.UserMapper;
import vn.foffice.backend.users.dto.UserReqDto;
import vn.foffice.backend.users.dto.UserResDto;
import vn.foffice.backend.users.entity.AppUser;

import java.util.Locale;
import java.util.UUID;

import static vn.foffice.backend.access.Errors.check;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements IUserService {
    private final AppUserRepository users;
    private final AppRoleRepository roles;
    private final UserMapper mapper;
    private final PasswordEncoder encoder;
    private final CommandRepository commands;
    private final AccessRepository access;
    private final ICredentialService credentials;

    public AppUser create(UserReqDto input,String password) {
        var user = mapper.toEntity(input);
        user.setRole(roles.findByName("USER").orElseThrow());
        user.setUsername(input.username().trim());
        user.setEmail(input.email().trim().toLowerCase(Locale.ROOT));
        user.setFullName(input.fullName().trim());
        user.setActive(true);
        user.setChangePassword(password==null);
        if (password!=null) {
            credentials.validate(password);
            user.setPassword(encoder.encode(password));
        }
        return users.saveAndFlush(user);
    }

    public UserResDto addUser(UUID actor,UserReqDto input) {
        check(access.admin(actor),403,"FORBIDDEN");
        return commands.run(actor,input,201,UserResDto.class,() -> {
            check(access.admin(actor),403,"FORBIDDEN");
            var user = create(input,null);
            credentials.temporary(user,null,"TEMP_INITIAL");
            commands.audit(actor,user.getId(),null,"ADMIN_CREATE",null);
            return mapper.toDto(user);
        });
    }
}
