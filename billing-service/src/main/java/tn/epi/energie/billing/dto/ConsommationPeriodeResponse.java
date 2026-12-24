package tn.epi.energie.billing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Consommation agregee renvoyee par reading-service (reponse OpenFeign).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConsommationPeriodeResponse {

    private Long compteurId;
    private LocalDate periodeDebut;
    private LocalDate periodeFin;
    private int nombreReleves;
    private double consommationTotale;
}
