package tn.epi.energie.security;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entree du microservice de securite.
 *
 * <p>Role : gerer les comptes utilisateurs et l'authentification par email.
 * Il expose uniquement trois actions REST sous {@code /api/auth} :
 * inscription ({@code signup}), connexion ({@code signin}) et consultation
 * du profil de l'utilisateur connecte ({@code profile}).</p>
 *
 * <p>Les mots de passe sont stockes hashes avec BCrypt. La connexion reussie
 * genere un JWT signe en HS512, valide ensuite par la Gateway et par ce
 * microservice (Resource Server) pour proteger {@code /api/auth/profile}.</p>
 */
@SpringBootApplication
public class SecurityServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecurityServiceApplication.class, args);
    }
}
