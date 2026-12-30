package vn.foffice.backend.access.impl;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.foffice.backend.abstraction.BaseResponse;
import vn.foffice.backend.access.Errors;
import vn.foffice.backend.access.IMemberService;
import vn.foffice.backend.access.dto.AccessDtos.Member;
import vn.foffice.backend.access.dto.LinkDto;
import vn.foffice.backend.users.dto.UserReqDto;

import java.util.Map;
import java.util.UUID;

import static vn.foffice.backend.access.impl.AccessQueryController.uid;

@RestController
@RequestMapping("/api/meeting/v1/contracts/{id}/accounts")
@RequiredArgsConstructor
public class MemberController {
    private final IMemberService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<Member> create(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,
                                      @Valid @RequestBody UserReqDto request) {
        return BaseResponse.buildCreatedSuccess(service.create(uid(jwt),id,request));
    }

    @PostMapping("/link")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<Member> link(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,
                                    @Valid @RequestBody LinkDto request) {
        return BaseResponse.buildCreatedSuccess(service.link(uid(jwt),id,request));
    }

    @PostMapping("/{memberId}/reissue-password")
    public BaseResponse<Member> reissue(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,
            @PathVariable UUID memberId,@RequestBody Map<String,Object> body) {
        Errors.check(body.isEmpty(),400,"INVALID_INPUT");
        return BaseResponse.buildSuccess(service.reissue(uid(jwt),id,memberId));
    }
}
