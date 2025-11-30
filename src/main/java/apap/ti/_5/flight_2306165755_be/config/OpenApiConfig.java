package apap.ti._5.flight_2306165755_be.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SCHEME_NAME = "BearerAuth";
    private static final String SCHEME = "bearer";

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            // 1. Metadata Dasar
            .info(new Info()
                .title("Flight Service API")
                .description("Dokumentasi API Penerbangan. Mencakup semua URL, Request Body, dan Response DTO secara otomatis.")
                .version("1.0.0")
            )
            // 2. Setup Keamanan JWT (Bearer Token)
            .components(new Components()
                .addSecuritySchemes(SCHEME_NAME, new SecurityScheme()
                    .name("Authorization")
                    .type(SecurityScheme.Type.HTTP)
                    .scheme(SCHEME)
                    .bearerFormat("JWT")
                    .description("Token JWT: Bearer <token>")
                )
            )
            // 3. Terapkan Security Scheme ke semua operasi
            .addSecurityItem(new SecurityRequirement().addList(SCHEME_NAME));
    }
}