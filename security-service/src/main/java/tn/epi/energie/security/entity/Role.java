package tn.epi.energie.security.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Role applicatif attribue a un utilisateur (ROLE_ADMIN ou ROLE_CLIENT).
 * Table {@code roles}, creee par la migration Flyway V1.
 */
@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nom complet du role Spring Security, par exemple ROLE_CLIENT. */
    @Column(name = "nom", nullable = false, unique = true, length = 50)
    private String nom;

    public Role(String nom) {
        this.nom = nom;
    }
}
