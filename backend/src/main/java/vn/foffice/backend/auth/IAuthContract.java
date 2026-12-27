package vn.foffice.backend.auth;


import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.foffice.backend.abstraction.BaseResponse;
import vn.foffice.backend.auth.dto.LogInReqDto;
import vn.foffice.backend.auth.dto.LogInResDto;

@RequestMapping("api/auth")
public interface IAuthContract {

    @PostMapping("/login")
    ResponseEntity<BaseResponse<LogInResDto>> login(@RequestBody @Valid LogInReqDto reqDto);
}
