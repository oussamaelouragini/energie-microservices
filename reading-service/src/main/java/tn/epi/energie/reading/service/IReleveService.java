package tn.epi.energie.reading.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.epi.energie.reading.dto.ConsommationPeriodeResponse;
import tn.epi.energie.reading.dto.ReleveRequest;
import tn.epi.energie.reading.dto.ReleveResponse;

import java.time.LocalDate;

/**
 * Contrat metier de gestion des releves.
 */
public interface IReleveService {

    ReleveResponse create(ReleveRequest request);

    /** Supprime un releve existant (ADMIN ou CLIENT proprietaire). */
    void delete(Long id, String userEmail, boolean admin);

    Page<ReleveResponse> search(Long compteurId, Boolean depassement, String emailClient, Pageable pageable);

    ReleveResponse findById(Long id, String userEmail, boolean admin);

    Page<ReleveResponse> findByCompteur(Long compteurId, String userEmail, boolean admin, Pageable pageable);

    ReleveResponse findDernierByCompteur(Long compteurId, String userEmail, boolean admin);

    ConsommationPeriodeResponse consommationPeriode(Long compteurId, LocalDate debut, LocalDate fin);
}
