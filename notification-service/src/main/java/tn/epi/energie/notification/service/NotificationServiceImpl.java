package tn.epi.energie.notification.service;

import jakarta.persistence.criteria.Predicate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.epi.energie.notification.dto.NotificationResponse;
import tn.epi.energie.notification.entity.Notification;
import tn.epi.energie.notification.entity.StatutEnvoi;
import tn.epi.energie.notification.event.SeuilDepasseEvent;
import tn.epi.energie.notification.exception.AccessDeniedException;
import tn.epi.energie.notification.exception.ResourceNotFoundException;
import tn.epi.energie.notification.mapper.NotificationMapper;
import tn.epi.energie.notification.repository.NotificationRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Implementation de la logique metier des notifications.
 *
 * <p>Traitement d'une alerte : construction de la Notification depuis
 * l'evenement, tentative d'envoi de l'email via MailHog, positionnement du
 * statut ENVOYEE ou ECHEC puis sauvegarde en base.</p>
 */
@Slf4j
@Service
@Transactional
public class NotificationServiceImpl implements INotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final IEmailService emailService;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   NotificationMapper notificationMapper,
                                   IEmailService emailService) {
        this.notificationRepository = notificationRepository;
        this.notificationMapper = notificationMapper;
        this.emailService = emailService;
    }

    @Override
    public NotificationResponse traiterSeuilDepasse(SeuilDepasseEvent event) {
        Notification notification = notificationMapper.fromEvent(event);
        try {
            emailService.envoyer(notification);
            notification.setStatutEnvoi(StatutEnvoi.ENVOYEE);
            log.info("Email d'alerte envoye a {} pour le compteur {}",
                    notification.getDestinataire(), notification.getReferenceCompteur());
        } catch (Exception ex) {
            notification.setStatutEnvoi(StatutEnvoi.ECHEC);
            log.warn("Echec de l'envoi de l'email d'alerte a {} : {}",
                    notification.getDestinataire(), ex.getMessage());
        }
        return notificationMapper.toResponse(notificationRepository.save(notification));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> search(Boolean lue, String emailClient, Pageable pageable) {
        Specification<Notification> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (lue != null) {
                predicates.add(cb.equal(root.get("lue"), lue));
            }
            if (emailClient != null && !emailClient.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("destinataire")),
                        emailClient.trim().toLowerCase(Locale.ROOT)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return notificationRepository.findAll(specification, pageable)
                .map(notificationMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationResponse findById(Long id, String userEmail, boolean admin) {
        Notification notification = getNotificationOrThrow(id);
        checkOwnership(notification, userEmail, admin);
        return notificationMapper.toResponse(notification);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> findByCompteur(Long compteurId, String userEmail, boolean admin,
                                                     Pageable pageable) {
        if (admin) {
            return notificationRepository.findByCompteurId(compteurId, pageable)
                    .map(notificationMapper::toResponse);
        }
        return notificationRepository.findByCompteurIdAndDestinataireIgnoreCase(
                compteurId, requireEmail(userEmail), pageable).map(notificationMapper::toResponse);
    }

    @Override
    public NotificationResponse marquerLue(Long id, String userEmail, boolean admin) {
        Notification notification = getNotificationOrThrow(id);
        checkOwnership(notification, userEmail, admin);
        notification.setLue(true);
        return notificationMapper.toResponse(notificationRepository.save(notification));
    }

    @Override
    public void delete(Long id, String userEmail, boolean admin) {
        // La notification doit exister (sinon 404), appartenir a l'utilisateur (ou admin), puis etre supprimee
        Notification notification = getNotificationOrThrow(id);
        checkOwnership(notification, userEmail, admin);
        notificationRepository.delete(notification);
    }

    private Notification getNotificationOrThrow(Long id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification introuvable : " + id));
    }

    private void checkOwnership(Notification notification, String userEmail, boolean admin) {
        if (!admin && (userEmail == null
                || !notification.getDestinataire().equalsIgnoreCase(userEmail.trim()))) {
            throw new AccessDeniedException("Vous n'avez pas acces a cette notification");
        }
    }

    private String requireEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Utilisateur non authentifie");
        }
        return email.trim();
    }
}
