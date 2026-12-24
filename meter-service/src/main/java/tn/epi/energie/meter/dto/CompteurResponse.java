package tn.epi.energie.meter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.epi.energie.meter.entity.TypeCompteur;

/**
 * Representation d'un compteur renvoyee par l'API publique et l'API interne.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Compteur d'energie")
public class CompteurResponse {

    private Long id;
    private String reference;
    private TypeCompteur type;
    private Double seuilMensuel;
    private String emailClient;
}
