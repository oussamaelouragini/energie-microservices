package tn.epi.energie.security.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Compte utilisateur du service de securite.
 *
 * <p>L'email est l'identifiant unique de connexion (connexion par email
 * uniquement). Le mot de passe n'est jamais stocke en clair : il est hashe
 * avec BCrypt avant sauvegarde. Un utilisateur possede un ou plusieurs roles
 * via la table d'association {@code user_roles}.</p>
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Email unique, normalise en minuscules, servant d'identifiant de connexion. */
    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    /** Mot de passe hashe (BCrypt), jamais expose dans les DTO. */
    @Column(name = "password", nullable = false)
    private String password;

    /** Indique si le compte est actif. */
    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    /** Date et heure de creation du compte. */
    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    /**
     * Roles de l'utilisateur. Chargement LAZY par defaut ; les requetes du
     * repository utilisent @EntityGraph pour charger les roles en une seule requete.
     */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();
}
