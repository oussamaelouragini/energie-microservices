package tn.epi.energie.simulator.dto;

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
 * Releve envoye a reading-service par le simulateur (format de ReleveRequest).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Releve de consommation envoye par le simulateur")
public class ReleveRequest {

    @NotNull(message = "L'identifiant du compteur est obligatoire")
    @Positive(message = "L'identifiant du compteur doit etre positif")
    private Long compteurId;

    @NotNull(message = "La valeur du releve est obligatoire")
    @PositiveOrZero(message = "La valeur du releve doit etre positive ou nulle")
    private Double valeur;

    /** Optionnel : par defaut, reading-service utilise la date et l'heure courantes. */
    private LocalDateTime dateReleve;
}
