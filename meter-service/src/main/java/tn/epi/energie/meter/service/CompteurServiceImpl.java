package tn.epi.energie.meter.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.epi.energie.meter.dto.CompteurRequest;
import tn.epi.energie.meter.dto.CompteurResponse;
import tn.epi.energie.meter.entity.Compteur;
import tn.epi.energie.meter.exception.AccessDeniedException;
import tn.epi.energie.meter.exception.ReferenceAlreadyExistsException;
import tn.epi.energie.meter.exception.ResourceNotFoundException;
import tn.epi.energie.meter.mapper.CompteurMapper;
import tn.epi.energie.meter.repository.CompteurRepository;

import java.util.Locale;

/**
 * Implementation de la logique metier des compteurs.
 *
 * <p>Regles : la reference est unique (insensible a la casse), le type est
 * limite aux valeurs ELECTRICITE/EAU/GAZ et un client ne peut consulter que
 * ses propres compteurs.</p>
 */
@Service
@Transactional
public class CompteurServiceImpl implements ICompteurService {

    private final CompteurRepository compteurRepository;
    private final CompteurMapper compteurMapper;

    public CompteurServiceImpl(CompteurRepository compteurRepository, CompteurMapper compteurMapper) {
        this.compteurRepository = compteurRepository;
        this.compteurMapper = compteurMapper;
    }

    @Override
    public CompteurResponse create(CompteurRequest request) {
        String reference = normalizeReference(request.getReference());
        if (compteurRepository.existsByReferenceIgnoreCase(reference)) {
            throw new ReferenceAlreadyExistsException("Un compteur existe deja avec la reference : " + reference);
        }
        Compteur compteur = new Compteur();
        compteurMapper.updateEntity(request, compteur);
        compteur.setReference(reference);
        return compteurMapper.toResponse(compteurRepository.save(compteur));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CompteurResponse> findAll(Pageable pageable) {
        return compteurRepository.findAll(pageable).map(compteurMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CompteurResponse> findByEmailClient(String emailClient, Pageable pageable) {
        return compteurRepository.findByEmailClientIgnoreCase(normalizeEmail(emailClient), pageable)
                .map(compteurMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public CompteurResponse findById(Long id, String userEmail, boolean admin) {
        Compteur compteur = getCompteurOrThrow(id);
        if (!admin && (userEmail == null
                || !compteur.getEmailClient().equalsIgnoreCase(userEmail.trim()))) {
            throw new AccessDeniedException("Vous n'avez pas acces a ce compteur");
        }
        return compteurMapper.toResponse(compteur);
    }

    @Override
    @Transactional(readOnly = true)
    public CompteurResponse findByIdInternal(Long id) {
        return compteurMapper.toResponse(getCompteurOrThrow(id));
    }

    @Override
    public CompteurResponse update(Long id, CompteurRequest request) {
        Compteur compteur = getCompteurOrThrow(id);
        String reference = normalizeReference(request.getReference());
        if (compteurRepository.existsByReferenceIgnoreCaseAndIdNot(reference, id)) {
            throw new ReferenceAlreadyExistsException("Un compteur existe deja avec la reference : " + reference);
        }
        compteurMapper.updateEntity(request, compteur);
        compteur.setReference(reference);
        return compteurMapper.toResponse(compteurRepository.save(compteur));
    }

    @Override
    public void delete(Long id, String userEmail, boolean admin) {
        Compteur compteur = getCompteurOrThrow(id);
        // Un client ne peut supprimer que ses propres compteurs ; un admin supprime tout
        if (!admin && (userEmail == null
                || !compteur.getEmailClient().equalsIgnoreCase(userEmail.trim()))) {
            throw new AccessDeniedException("Vous n'avez pas acces a ce compteur");
        }
        compteurRepository.delete(compteur);
    }

    private Compteur getCompteurOrThrow(Long id) {
        return compteurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Compteur introuvable : " + id));
    }

    private String normalizeReference(String reference) {
        return reference == null ? null : reference.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
