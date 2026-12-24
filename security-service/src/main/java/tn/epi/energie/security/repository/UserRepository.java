package tn.epi.energie.security.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.epi.energie.security.entity.User;

import java.util.Optional;

/**
 * Acces aux donnees des utilisateurs.
 * L'email (insensible a la casse) est la cle fonctionnelle de recherche.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Recherche un utilisateur par email en chargeant ses roles en une seule requete
     * (evite le probleme N+1 grace a @EntityGraph).
     */
    @EntityGraph(attributePaths = "roles")
    Optional<User> findByEmailIgnoreCase(String email);

    /** Verifie l'unicite de l'email avant une inscription. */
    boolean existsByEmailIgnoreCase(String email);
}
