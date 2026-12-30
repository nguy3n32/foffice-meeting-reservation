package vn.foffice.backend.users;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.foffice.backend.abstraction.BaseResponse;
import vn.foffice.backend.users.dto.UserReqDto;
import vn.foffice.backend.users.dto.UserResDto;

@RequestMapping("api/user")
public interface UserContract {

    @PostMapping("")
    @PreAuthorize("hasAuthority('create:APP_USER')")
    ResponseEntity<BaseResponse<UserResDto>> addUser(@AuthenticationPrincipal Jwt jwt, @RequestBody @Valid UserReqDto reqDto);
}
