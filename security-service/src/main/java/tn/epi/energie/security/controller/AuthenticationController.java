package tn.epi.energie.security.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.epi.energie.security.dto.AuthResponse;
import tn.epi.energie.security.dto.SigninRequest;
import tn.epi.energie.security.dto.SignupRequest;
import tn.epi.energie.security.dto.UserDTO;
import tn.epi.energie.security.service.IAuthenticationService;

/**
 * Controleur REST du service de securite.
 *
 * <p>Expose uniquement les trois actions demandees :</p>
 * <ul>
 *   <li>POST /api/auth/signup : creer un compte client ;</li>
 *   <li>POST /api/auth/signin : se connecter avec email + mot de passe et obtenir un JWT ;</li>
 *   <li>GET  /api/auth/profile : consulter le profil de l'utilisateur authentifie.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentification", description = "Inscription, connexion par email et profil")
public class AuthenticationController {

    private final IAuthenticationService authenticationService;

    public AuthenticationController(IAuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Inscrire un nouveau client",
            description = "Cree un compte avec le role ROLE_CLIENT. Retourne le profil cree sans mot de passe.")
    public UserDTO signup(@Valid @RequestBody SignupRequest request) {
        return authenticationService.signup(request);
    }

    @PostMapping("/signin")
    @Operation(summary = "Se connecter par email",
            description = "Verifie email et mot de passe puis retourne un JWT (Bearer).")
    public AuthResponse signin(@Valid @RequestBody SigninRequest request) {
        return authenticationService.signin(request);
    }

    @GetMapping("/profile")
    @Operation(summary = "Profil de l'utilisateur connecte",
            description = "Exige un JWT valide dans l'en-tete Authorization: Bearer <token>.",
            security = @SecurityRequirement(name = "Bearer Authentication"))
    public UserDTO profile(Authentication authentication) {
        // authentication.getName() correspond au subject du JWT, c'est-a-dire l'email
        return authenticationService.profile(authentication.getName());
    }
}
