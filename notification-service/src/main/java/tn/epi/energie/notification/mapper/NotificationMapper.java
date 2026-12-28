package tn.epi.energie.notification.mapper;

import org.springframework.stereotype.Component;
import tn.epi.energie.notification.dto.NotificationResponse;
import tn.epi.energie.notification.entity.Notification;
import tn.epi.energie.notification.event.SeuilDepasseEvent;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Mapper entre l'entite Notification, le DTO de reponse et l'evenement recu.
 */
@Component
public class NotificationMapper {

    /** Convertit une entite Notification en DTO de reponse. */
    public NotificationResponse toResponse(Notification notification) {
        if (notification == null) {
            return null;
        }
        return NotificationResponse.builder()
                .id(notification.getId())
                .compteurId(notification.getCompteurId())
                .releveId(notification.getReleveId())
                .referenceCompteur(notification.getReferenceCompteur())
                .destinataire(notification.getDestinataire())
                .sujet(notification.getSujet())
                .message(notification.getMessage())
                .valeurReleve(notification.getValeurReleve())
                .seuil(notification.getSeuil())
                .statutEnvoi(notification.getStatutEnvoi())
                .lue(notification.isLue())
                .dateEnvoi(notification.getDateEnvoi())
                .build();
    }

    /**
     * Construit une Notification a partir de l'evenement SeuilDepasseEvent.
     * Le statut d'envoi est renseigne ensuite par le service apres l'envoi de l'email.
     */
    public Notification fromEvent(SeuilDepasseEvent event) {
        Notification notification = new Notification();
        notification.setCompteurId(event.getCompteurId());
        notification.setReleveId(event.getReleveId());
        notification.setReferenceCompteur(event.getReferenceCompteur());
        notification.setDestinataire(event.getClientEmail().trim().toLowerCase(Locale.ROOT));
        notification.setValeurReleve(event.getValeurReleve());
        notification.setSeuil(event.getSeuil());
        notification.setSujet("Alerte seuil depasse - " + event.getReferenceCompteur());
        // Le seuil est un seuil d'alerte compare a la valeur du releve (et non une consommation mensuelle cumulee)
        notification.setMessage(String.format(Locale.ROOT,
                "Le releve du compteur %s (valeur %.2f) depasse le seuil d'alerte de %.2f.",
                event.getReferenceCompteur(), event.getValeurReleve(), event.getSeuil()));
        notification.setLue(false);
        notification.setDateEnvoi(LocalDateTime.now());
        return notification;
    }
}
