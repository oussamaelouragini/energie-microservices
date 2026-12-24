package tn.epi.energie.reading.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Donnees recues pour creer un releve de consommation.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Creation d'un releve de consommation")
public class ReleveRequest {

    @NotNull(message = "L'identifiant du compteur est obligatoire")
    @Positive(message = "L'identifiant du compteur doit etre positif")
    @Schema(example = "1")
    private Long compteurId;

    @NotNull(message = "La valeur du releve est obligatoire")
    @PositiveOrZero(message = "La valeur du releve doit etre positive ou nulle")
    @Schema(example = "125.5")
    private Double valeur;

    @Schema(example = "2026-12-22T10:15:00", description = "Optionnel : date et heure du releve (par defaut maintenant)")
    private LocalDateTime dateReleve;
}
