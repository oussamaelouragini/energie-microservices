package tn.epi.energie.billing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Point d'entree du microservice de facturation.
 *
 * <p>Role : generer les factures d'un compteur sur une periode. Le service
 * interroge reading-service (OpenFeign) pour la consommation totale et
 * meter-service pour l'email du client et la reference du compteur, puis
 * applique un calcul par tranches defini dans le Config Server.</p>
 */
@SpringBootApplication
@EnableFeignClients
public class BillingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BillingServiceApplication.class, args);
    }
}
