package tn.epi.energie.reading.mapper;

import org.springframework.stereotype.Component;
import tn.epi.energie.reading.dto.ReleveResponse;
import tn.epi.energie.reading.entity.Releve;

/**
 * Mapper entre l'entite Releve et le DTO ReleveResponse.
 */
@Component
public class ReleveMapper {

    /** Convertit une entite Releve en DTO de reponse. */
    public ReleveResponse toResponse(Releve releve) {
        if (releve == null) {
            return null;
        }
        return ReleveResponse.builder()
                .id(releve.getId())
                .compteurId(releve.getCompteurId())
                .referenceCompteur(releve.getReferenceCompteur())
                .emailClient(releve.getEmailClient())
                .valeur(releve.getValeur())
                .seuilApplique(releve.getSeuilApplique())
                .depassement(releve.isDepassement())
                .dateReleve(releve.getDateReleve())
                .build();
    }
}
