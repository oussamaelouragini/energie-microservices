package tn.epi.energie.security.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Reponse d'une connexion reussie : jeton JWT et informations utiles au client.
 * {@code expiresIn} est exprime en secondes.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Reponse d'authentification contenant le JWT")
public class AuthResponse {

    private String token;
    private String type;
    private String email;
    private List<String> roles;
    private long expiresIn;
}
