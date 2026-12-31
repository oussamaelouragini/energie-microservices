package tn.epi.energie.billing.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.epi.energie.billing.dto.FactureRequest;
import tn.epi.energie.billing.dto.FactureResponse;
import tn.epi.energie.billing.entity.StatutFacture;

/**
 * Contrat metier de gestion des factures.
 */
public interface IFactureService {

    FactureResponse generer(FactureRequest request);

    Page<FactureResponse> search(StatutFacture statut, String emailClient, Pageable pageable);

    FactureResponse findById(Long id, String userEmail, boolean admin);

    Page<FactureResponse> findByCompteur(Long compteurId, String userEmail, boolean admin, Pageable pageable);

    FactureResponse payer(Long id, String userEmail, boolean admin);

    /** Supprime une facture existante (ADMIN ou CLIENT proprietaire). */
    void delete(Long id, String userEmail, boolean admin);
}
