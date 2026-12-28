-- =====================================================================
-- V2 : donnees de demonstration pour les notifications
-- =====================================================================
INSERT INTO notifications (id, compteur_id, releve_id, reference_compteur, destinataire,
                           sujet, message, valeur_releve, seuil, statut_envoi, lue, date_envoi) VALUES
    (1, 2, 3, 'CPT-EAU-002', 'client@energie.tn',
     'Alerte seuil depasse - CPT-EAU-002',
     'Le releve du compteur CPT-EAU-002 (valeur 65,00) depasse le seuil d''alerte de 50,00.',
     65.0, 50.0, 'ENVOYEE', FALSE, '2026-12-15 08:16:00'),
    (2, 3, 4, 'CPT-GAZ-003', 'client2@energie.tn',
     'Alerte seuil depasse - CPT-GAZ-003',
     'Le releve du compteur CPT-GAZ-003 (valeur 130,00) depasse le seuil d''alerte de 120,00.',
     130.0, 120.0, 'ENVOYEE', TRUE, '2026-12-18 14:21:00');
