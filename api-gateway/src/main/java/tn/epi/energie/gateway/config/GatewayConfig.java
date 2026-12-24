package tn.epi.energie.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration du routage dynamique de la passerelle.
 *
 * <p>Principe (comme dans le TP6) : chaque route associe un predicat de chemin
 * ({@code path(...)}) a une URI de destination au format {@code lb://nom-service}.
 * Le prefixe {@code lb} indique a Spring Cloud LoadBalancer de demander a Eureka
 * l'adresse d'une instance disponible du service vise. Aucune URL ni aucun port
 * de microservice n'apparaissent donc dans cette classe.</p>
 *
 * <p>Les chemins {@code /internal/**} ne sont volontairement pas declares :
 * ils restent reserves aux appels internes OpenFeign entre microservices.</p>
 */
@Configuration
public class GatewayConfig {

    /**
     * Declare les six routes exposees par la Gateway, une par microservice.
     *
     * @param builder constructeur fluent de routes Spring Cloud Gateway
     * @return le localisateur de routes charge par la Gateway
     */
    @Bean
    public RouteLocator routesMicroservices(RouteLocatorBuilder builder) {
        return builder.routes()
                // Authentification par email : uniquement signup, signin et profile
                .route("security-service", route -> route
                        .path("/api/auth/**")
                        .uri("lb://security-service"))

                // Gestion des compteurs d'energie
                .route("meter-service", route -> route
                        .path("/api/compteurs/**")
                        .uri("lb://meter-service"))

                // Creation et consultation des releves de consommation
                .route("reading-service", route -> route
                        .path("/api/releves/**")
                        .uri("lb://reading-service"))

                // Generation et paiement des factures
                .route("billing-service", route -> route
                        .path("/api/factures/**")
                        .uri("lb://billing-service"))

                // Consultation des notifications d'alerte
                .route("notification-service", route -> route
                        .path("/api/notifications/**")
                        .uri("lb://notification-service"))

                // Pilotage du simulateur de compteur
                .route("meter-simulator", route -> route
                        .path("/api/simulateur/**")
                        .uri("lb://meter-simulator"))

                .build();
    }
}
