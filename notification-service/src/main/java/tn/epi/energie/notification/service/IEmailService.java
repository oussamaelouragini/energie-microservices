package tn.epi.energie.notification.service;

import tn.epi.energie.notification.entity.Notification;

/**
 * Contrat d'envoi des emails de notification.
 */
public interface IEmailService {

    void envoyer(Notification notification);
}
