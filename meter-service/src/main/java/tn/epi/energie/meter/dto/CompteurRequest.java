package tn.epi.energie.meter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.epi.energie.meter.entity.TypeCompteur;

/**
 * Donnees recues pour creer ou modifier un compteur.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Creation ou modification d'un compteur d'energie")
public class CompteurRequest {

    @NotBlank(message = "La reference est obligatoire")
    @Size(max = 50, message = "La reference ne doit pas depasser 50 caracteres")
    @Schema(example = "CPT-ELEC-004")
    private String reference;

    @NotNull(message = "Le type de compteur est obligatoire")
    @Schema(example = "ELECTRICITE")
    private TypeCompteur type;

    @NotNull(message = "Le seuil mensuel est obligatoire")
    @Positive(message = "Le seuil mensuel doit etre strictement positif")
    @Schema(example = "250.0")
    private Double seuilMensuel;

    @NotBlank(message = "L'email du client est obligatoire")
    @Email(message = "Le format de l'email du client est invalide")
    @Size(max = 150, message = "L'email du client ne doit pas depasser 150 caracteres")
    @Schema(example = "client@energie.tn")
    private String emailClient;
}
