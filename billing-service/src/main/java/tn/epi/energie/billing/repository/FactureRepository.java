package tn.epi.energie.billing.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import tn.epi.energie.billing.entity.Facture;

/**
 * Acces aux donnees des factures.
 */
@Repository
public interface FactureRepository extends JpaRepository<Facture, Long>, JpaSpecificationExecutor<Facture> {

    boolean existsByNumero(String numero);

    Page<Facture> findByCompteurId(Long compteurId, Pageable pageable);

    Page<Facture> findByCompteurIdAndEmailClientIgnoreCase(Long compteurId, String emailClient, Pageable pageable);
}
