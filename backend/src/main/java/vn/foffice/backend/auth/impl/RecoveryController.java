package vn.foffice.backend.auth.impl;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.foffice.backend.abstraction.BaseResponse;
import vn.foffice.backend.auth.IRecoveryService;
import vn.foffice.backend.auth.dto.RecoveryDtos.Confirm;
import vn.foffice.backend.auth.dto.RecoveryDtos.Request;
import vn.foffice.backend.auth.dto.RecoveryDtos.Result;
import vn.foffice.backend.auth.dto.RecoveryDtos.Ticket;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth/forgot-password")
@RequiredArgsConstructor
@SecurityRequirements
public class RecoveryController {
    private final IRecoveryService service;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ResponseEntity<BaseResponse<Ticket>> request(@Valid @RequestBody Request body,HttpServletRequest request) {
        return ResponseEntity.accepted().cacheControl(CacheControl.noStore())
                .body(new BaseResponse<>(service.request(body,request.getRemoteAddr()),"accepted",202));
    }

    @PostMapping("/confirm")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ResponseEntity<BaseResponse<Result>> confirm(@Valid @RequestBody Confirm body,HttpServletRequest request) {
        return ResponseEntity.accepted().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE,AuthController.cookie("",Duration.ZERO))
                .body(new BaseResponse<>(service.confirm(body,request.getRemoteAddr()),"accepted",202));
    }
}
