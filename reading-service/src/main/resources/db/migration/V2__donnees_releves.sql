-- =====================================================================
-- V2 : donnees de demonstration pour les releves
-- =====================================================================
INSERT INTO releves (id, compteur_id, reference_compteur, email_client, valeur, seuil_applique, depassement, date_releve) VALUES
    (1, 1, 'CPT-ELEC-001', 'client@energie.tn', 120.5, 300.0, FALSE, '2026-12-05 09:30:00'),
    (2, 1, 'CPT-ELEC-001', 'client@energie.tn', 150.0, 300.0, FALSE, '2026-12-12 10:00:00'),
    (3, 2, 'CPT-EAU-002', 'client@energie.tn', 65.0, 50.0, TRUE, '2026-12-15 08:15:00'),
    (4, 3, 'CPT-GAZ-003', 'client2@energie.tn', 130.0, 120.0, TRUE, '2026-12-18 14:20:00');
