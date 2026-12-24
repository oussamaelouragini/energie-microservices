package tn.epi.energie.reading.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration Swagger / OpenAPI du service des releves.
 */
@Configuration
public class OpenApiConfig {

    private static final String SCHEMA_NAME = "Bearer Authentication";

    @Bean
    public OpenAPI readingServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API reading-service")
                        .version("1.0")
                        .description("Releves de consommation, seuils et alertes RabbitMQ"))
                .addSecurityItem(new SecurityRequirement().addList(SCHEMA_NAME))
                .components(new Components().addSecuritySchemes(SCHEMA_NAME,
                        new SecurityScheme()
                                .name(SCHEMA_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
