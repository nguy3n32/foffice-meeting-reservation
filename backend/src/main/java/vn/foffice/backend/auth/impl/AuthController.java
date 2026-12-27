package vn.foffice.backend.auth.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.foffice.backend.abstraction.BaseResponse;
import vn.foffice.backend.auth.IAuthContract;
import vn.foffice.backend.auth.IAuthService;
import vn.foffice.backend.auth.dto.LogInReqDto;
import vn.foffice.backend.auth.dto.LogInResDto;

@RestController
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class AuthController implements IAuthContract {

    IAuthService authService;

    @Override
    public ResponseEntity<BaseResponse<LogInResDto>> login(LogInReqDto reqDto) {
        LogInResDto loginRes = authService.login(reqDto);
        return ResponseEntity.ok(BaseResponse.buildSuccess(loginRes));
    }
}
