package vn.foffice.backend.auth;

import org.springframework.security.oauth2.jwt.Jwt;
import vn.foffice.backend.auth.dto.PasswordDtos.Change;
import vn.foffice.backend.auth.dto.PasswordDtos.Initial;
import vn.foffice.backend.auth.dto.PasswordDtos.InitialResult;
import vn.foffice.backend.auth.dto.PasswordDtos.Result;

public interface IPasswordService {
    InitialResult initial(Initial request);
    Result change(Jwt jwt, Change request);
}
