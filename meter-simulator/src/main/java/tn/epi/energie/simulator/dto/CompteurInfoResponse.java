package tn.epi.energie.simulator.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Informations d'un compteur renvoyees par meter-service via OpenFeign.
 * Les champs correspondent au JSON de GET /internal/compteurs/{id}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompteurInfoResponse {

    private Long id;
    private String reference;
    private String type;
    private Double seuilMensuel;
    private String emailClient;
}
