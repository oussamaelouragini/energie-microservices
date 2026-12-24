package tn.epi.energie.notification.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import tn.epi.energie.notification.entity.Notification;

/**
 * Implementation de l'envoi d'emails via le serveur SMTP configure (MailHog
 * sur le port 1025 en developpement). L'envoi est synchrone : une exception
 * MailException remonte au service appelant qui marque la notification ECHEC.
 */
@Service
public class EmailServiceImpl implements IEmailService {

    private final JavaMailSender mailSender;
    private final String expediteur;

    public EmailServiceImpl(JavaMailSender mailSender,
                            @Value("${app.mail.expediteur}") String expediteur) {
        this.mailSender = mailSender;
        this.expediteur = expediteur;
    }

    @Override
    public void envoyer(Notification notification) {
        SimpleMailMessage email = new SimpleMailMessage();
        email.setFrom(expediteur);
        email.setTo(notification.getDestinataire());
        email.setSubject(notification.getSujet());
        email.setText(notification.getMessage());
        mailSender.send(email);
    }
}
