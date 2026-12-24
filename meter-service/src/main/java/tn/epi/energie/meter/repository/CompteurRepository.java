package tn.epi.energie.meter.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.epi.energie.meter.entity.Compteur;

import java.util.Optional;

/**
 * Acces aux donnees des compteurs.
 */
@Repository
public interface CompteurRepository extends JpaRepository<Compteur, Long> {

    /** Verifie l'unicite d'une reference (insensible a la casse). */
    boolean existsByReferenceIgnoreCase(String reference);

    /** Verifie l'unicite d'une reference en excluant le compteur en cours de modification. */
    boolean existsByReferenceIgnoreCaseAndIdNot(String reference, Long id);

    /** Recherche un compteur par sa reference. */
    Optional<Compteur> findByReferenceIgnoreCase(String reference);

    /** Liste paginee des compteurs d'un client (utilisee pour filtrer les reponses CLIENT). */
    Page<Compteur> findByEmailClientIgnoreCase(String emailClient, Pageable pageable);
}
