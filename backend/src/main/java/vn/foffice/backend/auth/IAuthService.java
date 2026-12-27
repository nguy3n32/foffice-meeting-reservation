package vn.foffice.backend.auth;

import vn.foffice.backend.auth.dto.LogInReqDto;
import vn.foffice.backend.auth.dto.LogInResDto;

public interface IAuthService {
    LogInResDto login(LogInReqDto reqDto);
}
