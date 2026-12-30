package vn.foffice.backend.access.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.foffice.backend.abstraction.BaseResponse;
import vn.foffice.backend.access.AccessRepository;
import vn.foffice.backend.access.dto.AccessDtos.Context;
import vn.foffice.backend.access.dto.AccessDtos.Me;
import vn.foffice.backend.access.dto.AccessDtos.Member;
import vn.foffice.backend.access.dto.PageResDto;
import vn.foffice.backend.users.AppUserRepository;

import java.util.UUID;

@RestController
@RequestMapping("/api/meeting/v1")
@RequiredArgsConstructor
public class AccessQueryController {
    private final AccessRepository access;
    private final AppUserRepository users;

    static UUID uid(Jwt jwt) { return UUID.fromString(jwt.getClaimAsString("uid")); }

    @GetMapping("/me")
    public BaseResponse<Me> me(@AuthenticationPrincipal Jwt jwt) {
        var user = users.findById(uid(jwt)).orElseThrow();
        return BaseResponse.buildSuccess(new Me(user.getId(),user.getFullName(),user.getEmail(),access.scopes(user.getId())));
    }

    @GetMapping("/account-contracts")
    public BaseResponse<PageResDto<Context>> search(@AuthenticationPrincipal Jwt jwt, @RequestParam UUID buildingId,
            @RequestParam(defaultValue="") String number,@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size) {
        return BaseResponse.buildSuccess(access.search(uid(jwt),buildingId,number.trim(),page,size));
    }

    @GetMapping("/contracts/{id}/account-context")
    public BaseResponse<Context> context(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id) {
        return BaseResponse.buildSuccess(access.context(uid(jwt),id,false));
    }

    @GetMapping("/contracts/{id}/accounts")
    public BaseResponse<PageResDto<Member>> members(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return BaseResponse.buildSuccess(access.members(uid(jwt),id,page,size));
    }
}
