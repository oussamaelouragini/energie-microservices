package tn.epi.energie.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Point d'entree du serveur de decouverte Eureka.
 *
 * <p>Role : tenir l'annuaire des microservices. Chaque service client
 * (api-gateway, puis les services metier) s'y enregistre avec son nom logique
 * et son adresse. La Gateway et OpenFeign interrogent cet annuaire pour
 * resoudre les URI du type {@code lb://nom-service}, sans URL en dur.</p>
 *
 * <p>La configuration (port 8761, mode autonome) est recuperee depuis le
 * config-server via {@code spring.config.import}.</p>
 */
@SpringBootApplication
@EnableEurekaServer
public class DiscoveryServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(DiscoveryServerApplication.class, args);
    }
}
