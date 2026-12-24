package tn.epi.energie.notification.listener;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.epi.energie.notification.event.SeuilDepasseEvent;
import tn.epi.energie.notification.service.INotificationService;

/**
 * Consommateur RabbitMQ des alertes de depassement de seuil.
 * Chaque message recu sur alerte.seuil.queue est converti en SeuilDepasseEvent
 * puis traite par le service de notification (email + sauvegarde).
 */
@Component
public class SeuilNotificationListener {

    private final INotificationService notificationService;

    public SeuilNotificationListener(INotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @RabbitListener(queues = "${app.rabbit.queue}")
    public void ecouterSeuilDepasse(SeuilDepasseEvent event) {
        notificationService.traiterSeuilDepasse(event);
    }
}
