package tn.epi.energie.security.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Donnees recues pour la connexion : email et mot de passe uniquement.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Demande de connexion par email et mot de passe")
public class SigninRequest {

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Le format de l'email est invalide")
    @Schema(example = "admin@energie.tn")
    private String email;

    @NotBlank(message = "Le mot de passe est obligatoire")
    @Schema(example = "Admin@12345")
    private String password;
}
