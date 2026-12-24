-- =====================================================================
-- V1 : creation de la table des compteurs d'energie (db_meter)
-- =====================================================================
CREATE TABLE compteurs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    reference VARCHAR(50) NOT NULL,
    type VARCHAR(20) NOT NULL,
    seuil_mensuel DOUBLE NOT NULL,
    email_client VARCHAR(150) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_compteurs_reference UNIQUE (reference)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
