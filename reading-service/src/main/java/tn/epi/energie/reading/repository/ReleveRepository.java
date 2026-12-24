package tn.epi.energie.reading.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import tn.epi.energie.reading.entity.Releve;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Acces aux donnees des releves.
 */
@Repository
public interface ReleveRepository extends JpaRepository<Releve, Long>, JpaSpecificationExecutor<Releve> {

    Page<Releve> findByCompteurId(Long compteurId, Pageable pageable);

    Page<Releve> findByCompteurIdAndEmailClientIgnoreCase(Long compteurId, String emailClient, Pageable pageable);

    Optional<Releve> findTopByCompteurIdOrderByDateReleveDescIdDesc(Long compteurId);

    Optional<Releve> findTopByCompteurIdAndEmailClientIgnoreCaseOrderByDateReleveDescIdDesc(
            Long compteurId, String emailClient);

    List<Releve> findByCompteurIdAndDateReleveBetweenOrderByDateReleveAsc(
            Long compteurId, LocalDateTime debut, LocalDateTime fin);
}
