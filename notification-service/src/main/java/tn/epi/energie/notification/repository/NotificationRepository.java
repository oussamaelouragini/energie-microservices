package tn.epi.energie.notification.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import tn.epi.energie.notification.entity.Notification;

/**
 * Acces aux donnees des notifications.
 */
@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long>,
        JpaSpecificationExecutor<Notification> {

    Page<Notification> findByCompteurId(Long compteurId, Pageable pageable);

    Page<Notification> findByCompteurIdAndDestinataireIgnoreCase(
            Long compteurId, String destinataire, Pageable pageable);
}
