package tn.epi.energie.meter.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.epi.energie.meter.dto.CompteurRequest;
import tn.epi.energie.meter.dto.CompteurResponse;

/**
 * Contrat metier de gestion des compteurs.
 */
public interface ICompteurService {

    CompteurResponse create(CompteurRequest request);

    Page<CompteurResponse> findAll(Pageable pageable);

    Page<CompteurResponse> findByEmailClient(String emailClient, Pageable pageable);

    CompteurResponse findById(Long id, String userEmail, boolean admin);

    /** Consultation interne (OpenFeign) sans controle d'appartenance. */
    CompteurResponse findByIdInternal(Long id);

    CompteurResponse update(Long id, CompteurRequest request);

    /** Supprime un compteur (ADMIN ou CLIENT proprietaire). */
    void delete(Long id, String userEmail, boolean admin);
}
