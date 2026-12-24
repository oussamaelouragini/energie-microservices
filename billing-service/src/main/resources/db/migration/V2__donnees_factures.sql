-- =====================================================================
-- V2 : donnees de demonstration pour les factures
-- Calcul par tranches : 0-200 a 0,35 puis au-dela a 0,50.
--   250 kWh -> 200 x 0,35 + 50 x 0,50 = 95,00
--   270,5 kWh -> 200 x 0,35 + 70,5 x 0,50 = 105,25
--   65 kWh -> 65 x 0,35 = 22,75
-- =====================================================================
INSERT INTO factures (id, numero, compteur_id, reference_compteur, email_client,
                      periode_debut, periode_fin, consommation_totale, montant,
                      statut, date_emission, date_paiement) VALUES
    (1, 'FAC-202612-0001', 1, 'CPT-ELEC-001', 'client@energie.tn',
     '2026-11-01', '2026-11-30', 250.0, 95.00,
     'PAYEE', '2026-12-01', '2026-12-05'),
    (2, 'FAC-202612-0002', 1, 'CPT-ELEC-001', 'client@energie.tn',
     '2026-12-01', '2026-12-31', 270.5, 105.25,
     'IMPAYEE', '2026-12-20', NULL),
    (3, 'FAC-202612-0003', 2, 'CPT-EAU-002', 'client@energie.tn',
     '2026-12-01', '2026-12-31', 65.0, 22.75,
     'IMPAYEE', '2026-12-20', NULL);
