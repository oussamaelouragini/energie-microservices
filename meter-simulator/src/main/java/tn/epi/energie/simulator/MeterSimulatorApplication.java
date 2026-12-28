package tn.epi.energie.simulator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Point d'entree du simulateur de compteur numerique.
 *
 * <p>Role : simuler un compteur d'energie en produisant periodiquement des
 * releves de consommation envoyes a reading-service via OpenFeign. Le service
 * expose des endpoints pour demarrer/arreter la simulation, consulter son
 * statut, envoyer un releve immediat et forcer un depassement du seuil
 * d'alerte (declenchant ainsi la chaine RabbitMQ puis email/notification).</p>
 */
@SpringBootApplication
@EnableFeignClients
public class MeterSimulatorApplication {

    public static void main(String[] args) {
        SpringApplication.run(MeterSimulatorApplication.class, args);
    }
}
