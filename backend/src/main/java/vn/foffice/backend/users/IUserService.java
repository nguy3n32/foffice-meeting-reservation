package vn.foffice.backend.users;

import vn.foffice.backend.users.dto.UserReqDto;
import vn.foffice.backend.users.dto.UserResDto;
import vn.foffice.backend.users.entity.AppUser;

import java.util.UUID;

public interface IUserService {

    UserResDto addUser(UUID actor, UserReqDto reqDto);
    AppUser create(UserReqDto input,String password);
}
