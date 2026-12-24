package tn.epi.energie.reading.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Representation d'un releve renvoyee par l'API.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Releve de consommation")
public class ReleveResponse {

    private Long id;
    private Long compteurId;
    private String referenceCompteur;
    private String emailClient;
    private Double valeur;
    private Double seuilApplique;
    private boolean depassement;
    private LocalDateTime dateReleve;
}
