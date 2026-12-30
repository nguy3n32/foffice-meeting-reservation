package vn.foffice.backend.config.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import static vn.foffice.backend.access.Errors.error;

@RequiredArgsConstructor
public class AccountStateFilter extends OncePerRequestFilter {
    private final JdbcClient db;
    private final ObjectMapper json;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken auth) {
            var jwt = auth.getToken();
            var uid = jwt.getClaimAsString("uid");
            Number cv = jwt.getClaim("cv");
            var state = uid == null || cv == null ? Optional.<Boolean>empty() :
                    db.sql("SELECT change_password FROM app_users WHERE id=? AND active AND deleted_at IS NULL AND credential_version=?")
                            .params(UUID.fromString(uid),cv.longValue()).query(Boolean.class).optional();
            if (state.orElse(true)) {
                int status = state.isPresent() ? 403 : 401;
                res.setStatus(status);
                res.setContentType("application/problem+json");
                json.writeValue(res.getOutputStream(),error(status,status==403 ?
                        "PASSWORD_CHANGE_REQUIRED" : "UNAUTHORIZED").getBody());
                return;
            }
        }
        chain.doFilter(req,res);
    }
}
