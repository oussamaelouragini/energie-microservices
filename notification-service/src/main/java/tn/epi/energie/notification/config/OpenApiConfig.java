package tn.epi.energie.notification.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration Swagger / OpenAPI du service de notification.
 */
@Configuration
public class OpenApiConfig {

    private static final String SCHEMA_NAME = "Bearer Authentication";

    @Bean
    public OpenAPI notificationServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API notification-service")
                        .version("1.0")
                        .description("Historique des alertes de depassement de seuil"))
                .addSecurityItem(new SecurityRequirement().addList(SCHEMA_NAME))
                .components(new Components().addSecuritySchemes(SCHEMA_NAME,
                        new SecurityScheme()
                                .name(SCHEMA_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
