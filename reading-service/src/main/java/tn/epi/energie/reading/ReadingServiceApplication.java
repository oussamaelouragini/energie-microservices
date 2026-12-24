package tn.epi.energie.reading;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Point d'entree du microservice de gestion des releves de consommation.
 *
 * <p>Role : enregistrer les releves d'un compteur. Avant chaque enregistrement,
 * le service interroge meter-service en OpenFeign pour verifier l'existence du
 * compteur et recuperer son seuil mensuel et l'email du client. Si la valeur
 * depasse le seuil, un evenement SeuilDepasseEvent est publie sur RabbitMQ.</p>
 */
@SpringBootApplication
@EnableFeignClients
public class ReadingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReadingServiceApplication.class, args);
    }
}
