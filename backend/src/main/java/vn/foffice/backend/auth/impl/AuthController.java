package vn.foffice.backend.auth.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import vn.foffice.backend.abstraction.BaseResponse;
import vn.foffice.backend.access.Errors;
import vn.foffice.backend.auth.IAuthContract;
import vn.foffice.backend.auth.IAuthService;
import vn.foffice.backend.auth.LoginOutcome;
import vn.foffice.backend.auth.SessionTokens;
import vn.foffice.backend.auth.dto.LogInReqDto;
import vn.foffice.backend.auth.dto.LogInResDto;

import java.time.Clock;
import java.time.Duration;

@RestController
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class AuthController implements IAuthContract {

    IAuthService authService;
    Clock clock;

    @Override
    public ResponseEntity<?> login(LogInReqDto loginReq) {
        return switch (authService.login(loginReq)) {
            case SessionTokens session -> response(session);
            case LoginOutcome.Required required ->
                    ResponseEntity.ok().cacheControl(CacheControl.noStore())
                        .header(HttpHeaders.SET_COOKIE, cookie("",Duration.ZERO))
                        .body(BaseResponse.buildSuccess(required.data()));
        };
    }

    @Override
    public ResponseEntity<BaseResponse<LogInResDto>> refresh(String raw) {
        return authService.refresh(raw).map(this::response)
                .orElseGet(() -> ResponseEntity.status(401).cacheControl(CacheControl.noStore()).build());
    }

    @Override
    public ResponseEntity<Void> logout(String raw) {
        authService.logout(raw);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    private ResponseEntity<BaseResponse<LogInResDto>> response(SessionTokens session) {
        var remaining = Duration.between(clock.instant(), session.expiresAt());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, cookie(session.refreshToken(), remaining))
                .body(BaseResponse.buildSuccess(session.login()));
    }

    @ExceptionHandler(AuthServiceImpl.PasswordRequired.class)
    ResponseEntity<?> blocked() {
        return ResponseEntity.status(403).header(HttpHeaders.SET_COOKIE,cookie("",Duration.ZERO))
                .body(Errors.error(403,"PASSWORD_CHANGE_REQUIRED").getBody());
    }

    static String cookie(String value, Duration maxAge) {
        return ResponseCookie.from("refresh_token", value)
                .path("/api/auth").secure(true).httpOnly(true).sameSite("Strict")
                .maxAge(Math.max(0, maxAge.plusNanos(999_999_999).toSeconds())).build().toString();
    }
}
