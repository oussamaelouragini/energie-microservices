package tn.epi.energie.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entree du microservice de notification.
 *
 * <p>Role : consommer les evenements SeuilDepasseEvent publies par
 * reading-service sur RabbitMQ (queue alerte.seuil.queue), enregistrer une
 * Notification en base et envoyer un email d'alerte via MailHog. Le service
 * expose aussi une API de consultation et de marquage des notifications.</p>
 */
@SpringBootApplication
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
