-- =====================================================================
-- V2 : donnees de demonstration pour les compteurs
-- Le client de test client@energie.tn possede les compteurs 1 et 2.
-- =====================================================================
INSERT INTO compteurs (id, reference, type, seuil_mensuel, email_client) VALUES
    (1, 'CPT-ELEC-001', 'ELECTRICITE', 300.0, 'client@energie.tn'),
    (2, 'CPT-EAU-002', 'EAU', 50.0, 'client@energie.tn'),
    (3, 'CPT-GAZ-003', 'GAZ', 120.0, 'client2@energie.tn');
