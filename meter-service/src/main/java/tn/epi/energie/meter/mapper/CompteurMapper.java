package tn.epi.energie.meter.mapper;

import org.springframework.stereotype.Component;
import tn.epi.energie.meter.dto.CompteurRequest;
import tn.epi.energie.meter.dto.CompteurResponse;
import tn.epi.energie.meter.entity.Compteur;

/**
 * Mapper entre l'entite Compteur et les DTO de l'API (pattern DTO du TP2).
 * L'entite JPA n'est jamais exposee directement dans les controleurs.
 */
@Component
public class CompteurMapper {

    /** Convertit une entite Compteur en DTO de reponse. */
    public CompteurResponse toResponse(Compteur compteur) {
        if (compteur == null) {
            return null;
        }
        return CompteurResponse.builder()
                .id(compteur.getId())
                .reference(compteur.getReference())
                .type(compteur.getType())
                .seuilMensuel(compteur.getSeuilMensuel())
                .emailClient(compteur.getEmailClient())
                .build();
    }

    /** Applique les donnees d'une requete sur une entite Compteur. */
    public void updateEntity(CompteurRequest request, Compteur compteur) {
        compteur.setReference(request.getReference().trim());
        compteur.setType(request.getType());
        compteur.setSeuilMensuel(request.getSeuilMensuel());
        compteur.setEmailClient(request.getEmailClient().trim().toLowerCase());
    }
}
