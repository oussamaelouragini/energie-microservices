package tn.epi.energie.reading.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Consommation agregee d'un compteur sur une periode (appel interne OpenFeign
 * par billing-service pour generer une facture).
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
