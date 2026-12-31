package tn.epi.energie.reading.service;

import feign.FeignException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.epi.energie.reading.client.CompteurClient;
import tn.epi.energie.reading.dto.CompteurInfoResponse;
import tn.epi.energie.reading.dto.ConsommationPeriodeResponse;
import tn.epi.energie.reading.dto.ReleveRequest;
import tn.epi.energie.reading.dto.ReleveResponse;
import tn.epi.energie.reading.entity.Releve;
import tn.epi.energie.reading.event.SeuilDepasseEvent;
import tn.epi.energie.reading.exception.AccessDeniedException;
import tn.epi.energie.reading.exception.BadRequestException;
import tn.epi.energie.reading.exception.ResourceNotFoundException;
import tn.epi.energie.reading.exception.ServiceUnavailableException;
import tn.epi.energie.reading.mapper.ReleveMapper;
import tn.epi.energie.reading.repository.ReleveRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Implementation de la logique metier des releves.
 *
 * <p>Flux de creation : appel OpenFeign a meter-service (existence, seuil, email),
 * calcul du depassement ({@code valeur > seuil}), sauvegarde puis publication
 * de {@link SeuilDepasseEvent} sur RabbitMQ en cas de depassement.</p>
 */
@Service
@Transactional
public class ReleveServiceImpl implements IReleveService {

    private final ReleveRepository releveRepository;
    private final ReleveMapper releveMapper;
    private final CompteurClient compteurClient;
    private final RabbitTemplate rabbitTemplate;
    private final String exchangeName;
    private final String routingKey;

    public ReleveServiceImpl(ReleveRepository releveRepository,
                             ReleveMapper releveMapper,
                             CompteurClient compteurClient,
                             RabbitTemplate rabbitTemplate,
                             @Value("${app.rabbit.exchange}") String exchangeName,
                             @Value("${app.rabbit.routing-key}") String routingKey) {
        this.releveRepository = releveRepository;
        this.releveMapper = releveMapper;
        this.compteurClient = compteurClient;
        this.rabbitTemplate = rabbitTemplate;
        this.exchangeName = exchangeName;
        this.routingKey = routingKey;
    }

    @Override
    public ReleveResponse create(ReleveRequest request) {
        // 1. Verification synchrone du compteur aupres de meter-service
        CompteurInfoResponse compteur = fetchCompteur(request.getCompteurId());

        // 2. Preparation du releve avec le seuil et l'email issus du compteur
        Releve releve = new Releve();
        releve.setCompteurId(compteur.getId());
        releve.setReferenceCompteur(compteur.getReference());
        releve.setEmailClient(compteur.getEmailClient());
        releve.setValeur(request.getValeur());
        releve.setSeuilApplique(compteur.getSeuilMensuel());
        releve.setDepassement(request.getValeur() > compteur.getSeuilMensuel());
        releve.setDateReleve(request.getDateReleve() != null ? request.getDateReleve() : LocalDateTime.now());

        Releve saved = releveRepository.save(releve);

        // 3. Publication asynchrone de l'alerte si le seuil est depasse
        if (saved.isDepassement()) {
            SeuilDepasseEvent event = SeuilDepasseEvent.builder()
                    .releveId(saved.getId())
                    .compteurId(saved.getCompteurId())
                    .referenceCompteur(saved.getReferenceCompteur())
                    .clientEmail(saved.getEmailClient())
                    .valeurReleve(saved.getValeur())
                    .seuil(saved.getSeuilApplique())
                    .dateReleve(saved.getDateReleve())
                    .build();
            try {
                rabbitTemplate.convertAndSend(exchangeName, routingKey, event);
            } catch (AmqpException ex) {
                throw new ServiceUnavailableException("Publication de l'alerte RabbitMQ impossible");
            }
        }
        return releveMapper.toResponse(saved);
    }

    @Override
    public void delete(Long id, String userEmail, boolean admin) {
        // Le releve doit exister (sinon 404), appartenir a l'utilisateur (ou admin), puis etre supprime
        Releve releve = releveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Releve introuvable : " + id));
        checkOwnership(releve, userEmail, admin);
        releveRepository.delete(releve);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReleveResponse> search(Long compteurId, Boolean depassement, String emailClient,
                                       Pageable pageable) {
        Specification<Releve> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (compteurId != null) {
                predicates.add(cb.equal(root.get("compteurId"), compteurId));
            }
            if (depassement != null) {
                predicates.add(cb.equal(root.get("depassement"), depassement));
            }
            if (emailClient != null && !emailClient.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("emailClient")),
                        emailClient.trim().toLowerCase(Locale.ROOT)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return releveRepository.findAll(specification, pageable).map(releveMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ReleveResponse findById(Long id, String userEmail, boolean admin) {
        Releve releve = releveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Releve introuvable : " + id));
        checkOwnership(releve, userEmail, admin);
        return releveMapper.toResponse(releve);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReleveResponse> findByCompteur(Long compteurId, String userEmail, boolean admin,
                                               Pageable pageable) {
        if (admin) {
            return releveRepository.findByCompteurId(compteurId, pageable).map(releveMapper::toResponse);
        }
        return releveRepository.findByCompteurIdAndEmailClientIgnoreCase(
                compteurId, requireEmail(userEmail), pageable).map(releveMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ReleveResponse findDernierByCompteur(Long compteurId, String userEmail, boolean admin) {
        Releve releve;
        if (admin) {
            releve = releveRepository.findTopByCompteurIdOrderByDateReleveDescIdDesc(compteurId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Aucun releve pour le compteur : " + compteurId));
        } else {
            releve = releveRepository
                    .findTopByCompteurIdAndEmailClientIgnoreCaseOrderByDateReleveDescIdDesc(
                            compteurId, requireEmail(userEmail))
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Aucun releve pour le compteur : " + compteurId));
        }
        return releveMapper.toResponse(releve);
    }

    @Override
    @Transactional(readOnly = true)
    public ConsommationPeriodeResponse consommationPeriode(Long compteurId, LocalDate debut, LocalDate fin) {
        if (debut == null || fin == null) {
            throw new BadRequestException("Les dates de debut et de fin sont obligatoires");
        }
        if (fin.isBefore(debut)) {
            throw new BadRequestException("La date de fin doit etre posterieure ou egale a la date de debut");
        }
        LocalDateTime debutJour = debut.atStartOfDay();
        LocalDateTime finJour = fin.atTime(LocalTime.MAX);
        List<Releve> releves = releveRepository
                .findByCompteurIdAndDateReleveBetweenOrderByDateReleveAsc(compteurId, debutJour, finJour);
        double total = releves.stream().mapToDouble(Releve::getValeur).sum();
        return ConsommationPeriodeResponse.builder()
                .compteurId(compteurId)
                .periodeDebut(debut)
                .periodeFin(fin)
                .nombreReleves(releves.size())
                .consommationTotale(total)
                .build();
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

    private void checkOwnership(Releve releve, String userEmail, boolean admin) {
        if (!admin && (userEmail == null
                || !releve.getEmailClient().equalsIgnoreCase(userEmail.trim()))) {
            throw new AccessDeniedException("Vous n'avez pas acces a ce releve");
        }
    }

    private String requireEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Utilisateur non authentifie");
        }
        return email.trim();
    }
}
