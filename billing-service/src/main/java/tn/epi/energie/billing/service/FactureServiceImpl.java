package tn.epi.energie.billing.service;

import feign.FeignException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.epi.energie.billing.client.CompteurClient;
import tn.epi.energie.billing.client.ReleveClient;
import tn.epi.energie.billing.dto.CompteurInfoResponse;
import tn.epi.energie.billing.dto.ConsommationPeriodeResponse;
import tn.epi.energie.billing.dto.FactureRequest;
import tn.epi.energie.billing.dto.FactureResponse;
import tn.epi.energie.billing.entity.Facture;
import tn.epi.energie.billing.entity.StatutFacture;
import tn.epi.energie.billing.exception.AccessDeniedException;
import tn.epi.energie.billing.exception.BadRequestException;
import tn.epi.energie.billing.exception.ResourceNotFoundException;
import tn.epi.energie.billing.exception.ServiceUnavailableException;
import tn.epi.energie.billing.mapper.FactureMapper;
import tn.epi.energie.billing.repository.FactureRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Implementation de la logique metier de facturation.
 *
 * <p>Calcul par tranches : la consommation jusqu'a la limite de la premiere
 * tranche (200 kWh par defaut) est facturee au premier tarif, le surplus est
 * facture au tarif superieur. Les tarifs sont lus depuis le Config Server.</p>
 */
@Service
@Transactional
public class FactureServiceImpl implements IFactureService {

    private final FactureRepository factureRepository;
    private final FactureMapper factureMapper;
    private final CompteurClient compteurClient;
    private final ReleveClient releveClient;
    private final double limiteTranche1;
    private final double prixTranche1;
    private final double prixTranche2;

    public FactureServiceImpl(FactureRepository factureRepository,
                              FactureMapper factureMapper,
                              CompteurClient compteurClient,
                              ReleveClient releveClient,
                              @Value("${app.facturation.tranche1.limite}") double limiteTranche1,
                              @Value("${app.facturation.tranche1.prix}") double prixTranche1,
                              @Value("${app.facturation.tranche2.prix}") double prixTranche2) {
        this.factureRepository = factureRepository;
        this.factureMapper = factureMapper;
        this.compteurClient = compteurClient;
        this.releveClient = releveClient;
        this.limiteTranche1 = limiteTranche1;
        this.prixTranche1 = prixTranche1;
        this.prixTranche2 = prixTranche2;
    }

    @Override
    public FactureResponse generer(FactureRequest request) {
        // 1. Validation de la periode
        if (request.getPeriodeFin().isBefore(request.getPeriodeDebut())) {
            throw new BadRequestException(
                    "La date de fin de periode doit etre posterieure ou egale a la date de debut");
        }

        // 2. Recuperation du compteur (meter-service) et de la consommation (reading-service)
        CompteurInfoResponse compteur = fetchCompteur(request.getCompteurId());
        ConsommationPeriodeResponse consommation = fetchConsommation(
                request.getCompteurId(), request.getPeriodeDebut(), request.getPeriodeFin());
        if (consommation.getNombreReleves() == 0) {
            throw new BadRequestException("Aucun releve sur la periode demandee pour le compteur "
                    + request.getCompteurId());
        }

        // 3. Calcul du montant par tranches et creation de la facture IMPAYEE
        double total = consommation.getConsommationTotale();
        Facture facture = new Facture();
        facture.setNumero(genererNumero());
        facture.setCompteurId(compteur.getId());
        facture.setReferenceCompteur(compteur.getReference());
        facture.setEmailClient(compteur.getEmailClient());
        facture.setPeriodeDebut(request.getPeriodeDebut());
        facture.setPeriodeFin(request.getPeriodeFin());
        facture.setConsommationTotale(total);
        facture.setMontant(calculerMontant(total));
        facture.setStatut(StatutFacture.IMPAYEE);
        facture.setDateEmission(LocalDate.now());
        facture.setDatePaiement(null);

        return factureMapper.toResponse(factureRepository.save(facture));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<FactureResponse> search(StatutFacture statut, String emailClient, Pageable pageable) {
        Specification<Facture> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (statut != null) {
                predicates.add(cb.equal(root.get("statut"), statut));
            }
            if (emailClient != null && !emailClient.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("emailClient")),
                        emailClient.trim().toLowerCase(Locale.ROOT)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return factureRepository.findAll(specification, pageable).map(factureMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public FactureResponse findById(Long id, String userEmail, boolean admin) {
        Facture facture = getFactureOrThrow(id);
        checkOwnership(facture, userEmail, admin);
        return factureMapper.toResponse(facture);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<FactureResponse> findByCompteur(Long compteurId, String userEmail, boolean admin,
                                                Pageable pageable) {
        if (admin) {
            return factureRepository.findByCompteurId(compteurId, pageable).map(factureMapper::toResponse);
        }
        return factureRepository.findByCompteurIdAndEmailClientIgnoreCase(
                compteurId, requireEmail(userEmail), pageable).map(factureMapper::toResponse);
    }

    @Override
    public FactureResponse payer(Long id, String userEmail, boolean admin) {
        Facture facture = getFactureOrThrow(id);
        checkOwnership(facture, userEmail, admin);
        if (facture.getStatut() == StatutFacture.PAYEE) {
            throw new BadRequestException("Cette facture est deja payee");
        }
        facture.setStatut(StatutFacture.PAYEE);
        facture.setDatePaiement(LocalDate.now());
        return factureMapper.toResponse(factureRepository.save(facture));
    }

    @Override
    public void delete(Long id, String userEmail, boolean admin) {
        // La facture doit exister (sinon 404), appartenir a l'utilisateur (ou admin), puis etre supprimee
        Facture facture = getFactureOrThrow(id);
        checkOwnership(facture, userEmail, admin);
        factureRepository.delete(facture);
    }

    /**
     * Calcule le montant par tranches :
     * - consommation <= limite : consommation x prix tranche 1 ;
     * - au-dela : limite x prix tranche 1 + (consommation - limite) x prix tranche 2.
     * Le resultat est arrondi a 2 decimales (demi-valeur superieure).
     */
    private double calculerMontant(double consommation) {
        BigDecimal conso = BigDecimal.valueOf(consommation);
        BigDecimal limite = BigDecimal.valueOf(limiteTranche1);
        BigDecimal prix1 = BigDecimal.valueOf(prixTranche1);
        BigDecimal prix2 = BigDecimal.valueOf(prixTranche2);

        BigDecimal montant;
        if (conso.compareTo(limite) <= 0) {
            montant = conso.multiply(prix1);
        } else {
            BigDecimal dansPremiereTranche = limite.multiply(prix1);
            BigDecimal surplus = conso.subtract(limite).multiply(prix2);
            montant = dansPremiereTranche.add(surplus);
        }
        return montant.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    /** Genere un numero unique de facture (date + identifiant aleatoire court). */
    private String genererNumero() {
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String suffixe = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        return "FAC-" + date + "-" + suffixe;
    }

    private CompteurInfoResponse fetchCompteur(Long compteurId) {
        try {
            return compteurClient.getCompteur(compteurId);
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Compteur introuvable : " + compteurId);
        } catch (FeignException ex) {
            throw new ServiceUnavailableException("Le service meter-service est indisponible");
        }
    }

    private ConsommationPeriodeResponse fetchConsommation(Long compteurId, LocalDate debut, LocalDate fin) {
        try {
            return releveClient.getConsommationPeriode(compteurId, debut, fin);
        } catch (FeignException.BadRequest ex) {
            throw new BadRequestException("Periode invalide pour le service reading-service");
        } catch (FeignException ex) {
            throw new ServiceUnavailableException("Le service reading-service est indisponible");
        }
    }

    private Facture getFactureOrThrow(Long id) {
        return factureRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Facture introuvable : " + id));
    }

    private void checkOwnership(Facture facture, String userEmail, boolean admin) {
        if (!admin && (userEmail == null
                || !facture.getEmailClient().equalsIgnoreCase(userEmail.trim()))) {
            throw new AccessDeniedException("Vous n'avez pas acces a cette facture");
        }
    }

    private String requireEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Utilisateur non authentifie");
        }
        return email.trim();
    }
}
