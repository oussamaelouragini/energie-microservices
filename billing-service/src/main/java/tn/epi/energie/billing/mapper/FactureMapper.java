package tn.epi.energie.billing.mapper;

import org.springframework.stereotype.Component;
import tn.epi.energie.billing.dto.FactureResponse;
import tn.epi.energie.billing.entity.Facture;

/**
 * Mapper entre l'entite Facture et le DTO FactureResponse.
 */
@Component
public class FactureMapper {

    /** Convertit une entite Facture en DTO de reponse. */
    public FactureResponse toResponse(Facture facture) {
        if (facture == null) {
            return null;
        }
        return FactureResponse.builder()
                .id(facture.getId())
                .numero(facture.getNumero())
                .compteurId(facture.getCompteurId())
                .referenceCompteur(facture.getReferenceCompteur())
                .emailClient(facture.getEmailClient())
                .periodeDebut(facture.getPeriodeDebut())
                .periodeFin(facture.getPeriodeFin())
                .consommationTotale(facture.getConsommationTotale())
                .montant(facture.getMontant())
                .statut(facture.getStatut())
                .dateEmission(facture.getDateEmission())
                .datePaiement(facture.getDatePaiement())
                .build();
    }
}
