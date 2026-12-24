package tn.epi.energie.security.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration Swagger / OpenAPI (comme dans le TP4).
 * Ajoute le bouton Authorize pour saisir le JWT et tester les endpoints proteges.
 */
@Configuration
public class OpenApiConfig {

    private static final String SCHEMA_NAME = "Bearer Authentication";

    @Bean
    public OpenAPI securityServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API security-service")
                        .version("1.0")
                        .description("Authentification par email, JWT et profil utilisateur"))
                .addSecurityItem(new SecurityRequirement().addList(SCHEMA_NAME))
                .components(new Components().addSecuritySchemes(SCHEMA_NAME, createBearerScheme()));
    }

    private SecurityScheme createBearerScheme() {
        return new SecurityScheme()
                .name(SCHEMA_NAME)
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT");
    }
}
