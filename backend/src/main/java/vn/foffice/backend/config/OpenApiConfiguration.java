package vn.foffice.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

@Configuration
public class OpenApiConfiguration {

    @Bean
    public OpenAPI customizeOpenAPI() {
        final String schemeName = "bearer-jwt";
        return new OpenAPI()
                .info(new Info()
                        .title("MEETING ROOM RESERVATION API")
                        .version("v1.0.0")
                        .description("API documentation for Foffice application"))
                .components(new Components()
                        .addSecuritySchemes(schemeName, new SecurityScheme()
                                .name(schemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .in(SecurityScheme.In.HEADER)
                                .description("Enter JWT token with prefix 'Bearer '")))
                .addSecurityItem(new SecurityRequirement().addList(schemeName));
    }

    @Bean
    OpenApiCustomizer accessHeaders() {
        return api -> api.getPaths().forEach((path, item) -> {
            var op = item.getPost() != null ? item.getPost() : item.getPut();
            if (op == null || Set.of("/api/auth/login","/api/auth/logout","/api/auth/refresh-token").contains(path)) return;
            if (!path.startsWith("/api/meeting/v1/") && !path.startsWith("/api/auth/") && !path.equals("/api/user")) return;
            op.addParametersItem(header("Idempotency-Key","UUID"));
            if (path.startsWith("/api/auth/")) op.addParametersItem(header("X-Auth-Request","1"));
            if (item.getPut()!=null || path.startsWith("/api/meeting/v1/contracts/"))
                op.addParametersItem(header("If-Match","Quoted version"));
        });
    }

    private Parameter header(String name,String description) {
        return new Parameter().in("header").name(name).required(true)
                .description(description).schema(new StringSchema());
    }
}
