package tn.epi.energie.meter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entree du microservice de gestion des compteurs.
 *
 * <p>Role : gerer les compteurs d'energie (electricite, eau, gaz) : reference
 * unique, seuil mensuel et email du client proprietaire. Le service expose une
 * API publique sous {@code /api/compteurs} (protegee par la Gateway) et un
 * endpoint interne {@code /internal/compteurs/{id}} utilise par les autres
 * microservices via OpenFeign.</p>
 */
@SpringBootApplication
public class MeterServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MeterServiceApplication.class, args);
    }
}
