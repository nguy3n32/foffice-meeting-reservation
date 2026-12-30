package vn.foffice.backend.auth.impl;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.foffice.backend.abstraction.BaseResponse;
import vn.foffice.backend.auth.IPasswordService;
import vn.foffice.backend.auth.dto.PasswordDtos.Change;
import vn.foffice.backend.auth.dto.PasswordDtos.Initial;
import vn.foffice.backend.auth.dto.PasswordDtos.InitialResult;
import vn.foffice.backend.auth.dto.PasswordDtos.Result;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class PasswordController {
    private final IPasswordService service;

    @SecurityRequirements
    @PostMapping("/change-initial-password")
    public ResponseEntity<BaseResponse<InitialResult>> initial(@Valid @RequestBody Initial body) {
        return cleared(service.initial(body));
    }

    @PostMapping("/change-password")
    public ResponseEntity<BaseResponse<Result>> change(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Change body) {
        return cleared(service.change(jwt,body));
    }

    private <T> ResponseEntity<BaseResponse<T>> cleared(T result) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE,AuthController.cookie("",Duration.ZERO))
                .body(BaseResponse.buildSuccess(result));
    }
}
