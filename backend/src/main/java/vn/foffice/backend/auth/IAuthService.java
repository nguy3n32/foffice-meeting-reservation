package vn.foffice.backend.auth;

import vn.foffice.backend.auth.dto.LogInReqDto;

import java.util.Optional;

public interface IAuthService {
    LoginOutcome login(LogInReqDto reqDto);
    Optional<SessionTokens> refresh(String raw);
    void logout(String raw);
}
