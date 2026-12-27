package vn.foffice.backend.users;

import vn.foffice.backend.users.dto.UserReqDto;
import vn.foffice.backend.users.dto.UserResDto;

public interface IUserService {

    UserResDto createUser(UserReqDto reqDto);
}
