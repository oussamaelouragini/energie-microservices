package tn.epi.energie.security.mapper;

import org.springframework.stereotype.Component;
import tn.epi.energie.security.dto.UserDTO;
import tn.epi.energie.security.entity.Role;
import tn.epi.energie.security.entity.User;

import java.util.List;

/**
 * Mapper entre l'entite User et le DTO UserDTO.
 * Le mot de passe n'est jamais recopie dans le DTO (pattern DTO du TP2).
 */
@Component
public class UserMapper {

    /**
     * Convertit une entite User en UserDTO en exposant uniquement le nom des roles.
     * La liste des roles est triee pour rendre la reponse deterministe.
     */
    public UserDTO toDTO(User user) {
        if (user == null) {
            return null;
        }
        List<String> roles = user.getRoles().stream()
                .map(Role::getNom)
                .sorted()
                .toList();

        return UserDTO.builder()
                .id(user.getId())
                .email(user.getEmail())
                .roles(roles)
                .enabled(user.isEnabled())
                .dateCreation(user.getDateCreation())
                .build();
    }
}
