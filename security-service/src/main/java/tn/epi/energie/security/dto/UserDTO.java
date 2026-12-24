package tn.epi.energie.security.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Representation publique d'un utilisateur (sans mot de passe).
 * Utilisee pour la reponse de signup et de profile.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Profil public d'un utilisateur (sans mot de passe)")
public class UserDTO {

    private Long id;
    private String email;
    private List<String> roles;
    private boolean enabled;
    private LocalDateTime dateCreation;
}
