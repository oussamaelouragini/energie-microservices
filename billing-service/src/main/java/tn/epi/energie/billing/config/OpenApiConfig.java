package tn.epi.energie.billing.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration Swagger / OpenAPI du service de facturation.
 */
@Configuration
public class OpenApiConfig {

    private static final String SCHEMA_NAME = "Bearer Authentication";

    @Bean
    public OpenAPI billingServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API billing-service")
                        .version("1.0")
                        .description("Factures, calcul par tranches et paiement"))
                .addSecurityItem(new SecurityRequirement().addList(SCHEMA_NAME))
                .components(new Components().addSecuritySchemes(SCHEMA_NAME,
                        new SecurityScheme()
                                .name(SCHEMA_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
