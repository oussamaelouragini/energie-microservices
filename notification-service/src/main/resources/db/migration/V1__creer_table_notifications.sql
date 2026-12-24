-- =====================================================================
-- V1 : creation de la table des notifications d'alerte (db_notification)
-- Aucune cle etrangere : compteur_id et releve_id sont des references logiques.
-- =====================================================================
CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    compteur_id BIGINT NOT NULL,
    releve_id BIGINT NOT NULL,
    reference_compteur VARCHAR(50) NOT NULL,
    destinataire VARCHAR(150) NOT NULL,
    sujet VARCHAR(200) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    valeur_releve DOUBLE NOT NULL,
    seuil DOUBLE NOT NULL,
    statut_envoi VARCHAR(20) NOT NULL,
    lue BOOLEAN NOT NULL DEFAULT FALSE,
    date_envoi DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_notifications_compteur (compteur_id),
    INDEX idx_notifications_destinataire (destinataire)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
