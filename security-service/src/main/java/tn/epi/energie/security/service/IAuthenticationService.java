package tn.epi.energie.security.service;

import tn.epi.energie.security.dto.AuthResponse;
import tn.epi.energie.security.dto.SigninRequest;
import tn.epi.energie.security.dto.SignupRequest;
import tn.epi.energie.security.dto.UserDTO;

/**
 * Contrat metier des trois operations exposees par security-service :
 * inscription, connexion et profil.
 */
public interface IAuthenticationService {

    /** Cree un compte client (role ROLE_CLIENT) apres verification de l'unicite de l'email. */
    UserDTO signup(SignupRequest request);

    /** Authentifie l'utilisateur par email et mot de passe, puis retourne un JWT signe. */
    AuthResponse signin(SigninRequest request);

    /** Retourne le profil de l'utilisateur authentifie (identifie par l'email du JWT). */
    UserDTO profile(String email);
}
