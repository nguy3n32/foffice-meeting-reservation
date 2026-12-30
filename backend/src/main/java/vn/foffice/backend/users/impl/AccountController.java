package vn.foffice.backend.users.impl;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.foffice.backend.abstraction.BaseResponse;
import vn.foffice.backend.access.dto.PageResDto;
import vn.foffice.backend.users.IAccountService;
import vn.foffice.backend.users.dto.AccountDtos.Account;
import vn.foffice.backend.users.dto.AccountDtos.Created;
import vn.foffice.backend.users.dto.AccountDtos.Registration;
import vn.foffice.backend.users.dto.AccountDtos.Update;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/meeting/v1")
public class AccountController {
    private final IAccountService service;

    @PostMapping("/registrations")
    @SecurityRequirements
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<Created> register(@Valid @RequestBody Registration body) {
        return BaseResponse.buildCreatedSuccess(service.register(body));
    }

    @GetMapping("/accounts")
    public BaseResponse<PageResDto<Account>> search(@AuthenticationPrincipal Jwt jwt,@RequestParam UUID buildingId,
            @RequestParam String q,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return BaseResponse.buildSuccess(service.search(UUID.fromString(jwt.getClaimAsString("uid")),buildingId,q,page,size));
    }

    @PutMapping("/accounts/{id}")
    public BaseResponse<Account> update(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody Update body) {
        return BaseResponse.buildSuccess(service.update(UUID.fromString(jwt.getClaimAsString("uid")),id,body));
    }
}
