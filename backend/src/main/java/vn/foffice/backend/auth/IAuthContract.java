package vn.foffice.backend.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.foffice.backend.abstraction.BaseResponse;
import vn.foffice.backend.auth.dto.ChangeRequiredDto;
import vn.foffice.backend.auth.dto.LogInReqDto;
import vn.foffice.backend.auth.dto.LogInResDto;

@SecurityRequirements
@RequestMapping("api/auth")
public interface IAuthContract {

    record LoginResponse(int status, String message, @Schema(oneOf = {LogInResDto.class, ChangeRequiredDto.class}) Object data) {}

    @Operation(summary = "Đăng nhập hoặc yêu cầu đổi mật khẩu", responses = @ApiResponse(responseCode = "200", content = @Content(mediaType = "application/json", schema = @Schema(implementation = LoginResponse.class))))
    @Parameter(name = "X-Auth-Request", in = ParameterIn.HEADER, required = true, example = "1")
    @PostMapping("/login")
    ResponseEntity<?> login(@RequestBody @Valid LogInReqDto reqDto);

    @Parameter(name = "X-Auth-Request", in = ParameterIn.HEADER, required = true, example = "1")
    @Operation(summary = "Đổi cookie refresh_token lấy access token và cookie mới")
    @PostMapping("/refresh-token")
    ResponseEntity<BaseResponse<LogInResDto>> refresh(
            @CookieValue(name = "refresh_token", required = false) String raw);

    @Parameter(name = "X-Auth-Request", in = ParameterIn.HEADER, required = true, example = "1")
    @Operation(summary = "Thu hồi và xóa cookie refresh_token hiện tại")
    @PostMapping("/logout")
    ResponseEntity<Void> logout(@CookieValue(name = "refresh_token", required = false) String raw);
}
