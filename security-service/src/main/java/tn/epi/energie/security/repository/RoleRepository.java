package tn.epi.energie.security.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.epi.energie.security.entity.Role;

import java.util.Optional;

/**
 * Acces aux donnees des roles (ROLE_ADMIN, ROLE_CLIENT).
 */
@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    /** Recherche un role par son nom complet, par exemple ROLE_CLIENT. */
    Optional<Role> findByNom(String nom);
}
