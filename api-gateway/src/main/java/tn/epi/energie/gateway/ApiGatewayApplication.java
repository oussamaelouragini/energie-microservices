package tn.epi.energie.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entree de la passerelle API (Spring Cloud Gateway WebFlux).
 *
 * <p>Role : point d'entree unique des clients. Elle oriente chaque requete
 * HTTP vers le microservice competent grace aux routes dynamiques definies dans
 * {@link tn.epi.energie.gateway.config.GatewayConfig}. Les URI {@code lb://nom-service}
 * sont resolues par Eureka et Spring Cloud LoadBalancer : aucune adresse
 * {@code localhost:port} n'est ecrite en dur.</p>
 *
 * <p>La configuration (port 8080, Eureka, Actuator) est chargee depuis le
 * config-server. La securite JWT sera ajoutee a l'etape dediee.</p>
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
