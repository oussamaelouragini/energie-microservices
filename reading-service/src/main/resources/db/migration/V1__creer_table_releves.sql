-- =====================================================================
-- V1 : creation de la table des releves de consommation (db_reading)
-- Aucune cle etrangere : compteur_id est une reference logique vers db_meter.
-- =====================================================================
CREATE TABLE releves (
    id BIGINT NOT NULL AUTO_INCREMENT,
    compteur_id BIGINT NOT NULL,
    reference_compteur VARCHAR(50) NOT NULL,
    email_client VARCHAR(150) NOT NULL,
    valeur DOUBLE NOT NULL,
    seuil_applique DOUBLE NOT NULL,
    depassement BOOLEAN NOT NULL DEFAULT FALSE,
    date_releve DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_releves_compteur (compteur_id),
    INDEX idx_releves_email_client (email_client),
    INDEX idx_releves_date (date_releve)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
