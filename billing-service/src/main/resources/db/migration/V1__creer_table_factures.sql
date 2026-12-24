-- =====================================================================
-- V1 : creation de la table des factures (db_billing)
-- Aucune cle etrangere : compteur_id est une reference logique vers db_meter.
-- =====================================================================
CREATE TABLE factures (
    id BIGINT NOT NULL AUTO_INCREMENT,
    numero VARCHAR(40) NOT NULL,
    compteur_id BIGINT NOT NULL,
    reference_compteur VARCHAR(50) NOT NULL,
    email_client VARCHAR(150) NOT NULL,
    periode_debut DATE NOT NULL,
    periode_fin DATE NOT NULL,
    consommation_totale DOUBLE NOT NULL,
    montant DOUBLE NOT NULL,
    statut VARCHAR(20) NOT NULL,
    date_emission DATE NOT NULL,
    date_paiement DATE NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_factures_numero UNIQUE (numero),
    INDEX idx_factures_compteur (compteur_id),
    INDEX idx_factures_email_client (email_client),
    INDEX idx_factures_statut (statut)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
