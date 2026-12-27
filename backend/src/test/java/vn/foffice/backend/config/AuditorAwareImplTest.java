package vn.foffice.backend.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import static org.assertj.core.api.Assertions.assertThat;

class AuditorAwareImplTest {
    private final AuditorAwareImpl auditor = new AuditorAwareImpl();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void usesJwtSubject() {
        Jwt jwt = Jwt.withTokenValue("test").header("alg", "RS256").subject("admin").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationConverter().convert(jwt));
        assertThat(auditor.getCurrentAuditor()).contains("admin");
    }

    @Test
    void usesSystemWithoutAuthentication() {
        assertThat(auditor.getCurrentAuditor()).contains("system");
    }

    @Test
    void usesSystemForAnonymousRequests() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "test", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));
        assertThat(auditor.getCurrentAuditor()).contains("system");
    }

    @Test
    void ignoresUnverifiedUsername() {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.unauthenticated("admin", null));
        assertThat(auditor.getCurrentAuditor()).contains("system");
    }
}
