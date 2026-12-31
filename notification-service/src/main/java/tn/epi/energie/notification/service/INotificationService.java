package tn.epi.energie.notification.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.epi.energie.notification.dto.NotificationResponse;
import tn.epi.energie.notification.event.SeuilDepasseEvent;

/**
 * Contrat metier de gestion des notifications.
 */
public interface INotificationService {

    /** Traite un evenement de depassement : enregistre la notification et envoie l'email. */
    NotificationResponse traiterSeuilDepasse(SeuilDepasseEvent event);

    Page<NotificationResponse> search(Boolean lue, String emailClient, Pageable pageable);

    NotificationResponse findById(Long id, String userEmail, boolean admin);

    Page<NotificationResponse> findByCompteur(Long compteurId, String userEmail, boolean admin, Pageable pageable);

    NotificationResponse marquerLue(Long id, String userEmail, boolean admin);

    /** Supprime une notification existante (ADMIN ou CLIENT destinataire). */
    void delete(Long id, String userEmail, boolean admin);
}
