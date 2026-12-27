package vn.foffice.backend.users.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.foffice.backend.abstraction.BaseResponse;
import vn.foffice.backend.users.IUserService;
import vn.foffice.backend.users.UserContract;
import vn.foffice.backend.users.dto.UserReqDto;
import vn.foffice.backend.users.dto.UserResDto;

import java.net.URI;

@RestController
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class UserController implements UserContract {

    private static final String CONTROLLER_PATH = "/user";

    IUserService userService;


    @Override
    public ResponseEntity<BaseResponse<UserResDto>> addUser(UserReqDto reqDto) {
        var result = userService.addUser(reqDto);
        var response = BaseResponse.buildCreatedSuccess(result);
        return ResponseEntity.created(URI.create(CONTROLLER_PATH + "/" + result.getId())).body(response);
    }
}
