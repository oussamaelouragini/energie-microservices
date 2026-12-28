package tn.epi.energie.simulator.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Reponse de reading-service apres creation d'un releve (format ReleveResponse).
 * Les champs correspondent au JSON de POST /internal/releves.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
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
