package vn.foffice.backend.users.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import vn.foffice.backend.users.AppRoleRepository;
import vn.foffice.backend.users.AppUserRepository;
import vn.foffice.backend.users.IUserService;
import vn.foffice.backend.users.dto.UserMapper;
import vn.foffice.backend.users.dto.UserReqDto;
import vn.foffice.backend.users.dto.UserResDto;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class UserServiceImpl implements IUserService {

    AppUserRepository repository;
    UserMapper mapper;
    AppRoleRepository roleRepository;
    PasswordEncoder passwordEncoder;

    @Override
    public UserResDto addUser(UserReqDto reqDto) {
        var user = mapper.toEntity(reqDto);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        var role = roleRepository.findByName("USER").orElse(null);
        user.setRole(role);
        return mapper.toDto(repository.save(user));
    }
}
