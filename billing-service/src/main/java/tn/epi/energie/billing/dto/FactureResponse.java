package tn.epi.energie.billing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.epi.energie.billing.entity.StatutFacture;

import java.time.LocalDate;

/**
 * Representation d'une facture renvoyee par l'API.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Facture de consommation")
public class FactureResponse {

    private Long id;
    private String numero;
    private Long compteurId;
    private String referenceCompteur;
    private String emailClient;
    private LocalDate periodeDebut;
    private LocalDate periodeFin;
    private Double consommationTotale;
    private Double montant;
    private StatutFacture statut;
    private LocalDate dateEmission;
    private LocalDate datePaiement;
}
