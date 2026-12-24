package tn.epi.energie.billing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Donnees recues pour generer une facture sur une periode.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Demande de generation d'une facture")
public class FactureRequest {

    @NotNull(message = "L'identifiant du compteur est obligatoire")
    @Positive(message = "L'identifiant du compteur doit etre positif")
    @Schema(example = "1")
    private Long compteurId;

    @NotNull(message = "La date de debut de periode est obligatoire")
    @Schema(example = "2026-12-01")
    private LocalDate periodeDebut;

    @NotNull(message = "La date de fin de periode est obligatoire")
    @Schema(example = "2026-12-31")
    private LocalDate periodeFin;
}
