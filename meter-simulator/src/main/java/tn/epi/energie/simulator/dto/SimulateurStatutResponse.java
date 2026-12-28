package tn.epi.energie.simulator.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Etat courant du simulateur de compteur numerique.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Statut de la simulation du compteur numerique")
public class SimulateurStatutResponse {

    @Schema(description = "Vrai si la generation automatique de releves est active")
    private boolean actif;

    @Schema(description = "Compteur simule")
    private Long compteurId;

    @Schema(description = "Intervalle entre deux releves automatiques (secondes)")
    private int intervalleSecondes;

    @Schema(description = "Increment de consommation applique a chaque releve")
    private double pas;

    @Schema(description = "Derniere valeur simulee")
    private double valeurCourante;

    @Schema(description = "Nombre de releves envoyes depuis le dernier demarrage")
    private long nombreRelevesEnvoyes;

    @Schema(description = "Identifiant du dernier releve cree dans reading-service")
    private Long dernierReleveId;

    @Schema(description = "Vrai si le dernier releve a depasse le seuil d'alerte")
    private Boolean dernierDepassement;

    @Schema(description = "Date et heure du dernier releve envoye")
    private LocalDateTime dateDernierEnvoi;
}
