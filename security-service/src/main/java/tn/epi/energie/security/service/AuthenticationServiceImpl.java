package tn.epi.energie.security.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.epi.energie.security.dto.AuthResponse;
import tn.epi.energie.security.dto.SigninRequest;
import tn.epi.energie.security.dto.SignupRequest;
import tn.epi.energie.security.dto.UserDTO;
import tn.epi.energie.security.entity.Role;
import tn.epi.energie.security.entity.User;
import tn.epi.energie.security.exception.EmailAlreadyExistsException;
import tn.epi.energie.security.exception.InvalidCredentialsException;
import tn.epi.energie.security.exception.ResourceNotFoundException;
import tn.epi.energie.security.mapper.UserMapper;
import tn.epi.energie.security.repository.RoleRepository;
import tn.epi.energie.security.repository.UserRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Implementation de la logique metier d'authentification.
 *
 * <p>Flux :</p>
 * <ul>
 *   <li>signup : normalise l'email, verifie l'unicite, hash le mot de passe avec BCrypt,
 *       attribue ROLE_CLIENT et enregistre l'utilisateur ;</li>
 *   <li>signin : delegue la verification a AuthenticationManager puis signe un JWT HS512
 *       contenant subject=email, email, roles, iat et exp ;</li>
 *   <li>profile : relit l'utilisateur par l'email issu du JWT et retourne son profil public.</li>
 * </ul>
 */
@Service
@Transactional
public class AuthenticationServiceImpl implements IAuthenticationService {

    private static final String ROLE_CLIENT = "ROLE_CLIENT";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;
    private final long jwtExpiration;

    public AuthenticationServiceImpl(UserRepository userRepository,
                                     RoleRepository roleRepository,
                                     PasswordEncoder passwordEncoder,
                                     UserMapper userMapper,
                                     AuthenticationManager authenticationManager,
                                     JwtEncoder jwtEncoder,
                                     @Value("${app.security.jwt-expiration}") long jwtExpiration) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.authenticationManager = authenticationManager;
        this.jwtEncoder = jwtEncoder;
        this.jwtExpiration = jwtExpiration;
    }

    @Override
    public UserDTO signup(SignupRequest request) {
        String email = normalizeEmail(request.getEmail());

        // Unicite de l'email (insensible a la casse)
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyExistsException("Un compte existe deja avec cet email : " + email);
        }

        // Le role ROLE_CLIENT est obligatoire (insere par la migration Flyway V2)
        Role roleClient = roleRepository.findByNom(ROLE_CLIENT)
                .orElseThrow(() -> new IllegalStateException("Le role " + ROLE_CLIENT + " est absent de la base"));

        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEnabled(true);
        user.setDateCreation(LocalDateTime.now());
        Set<Role> roles = new HashSet<>();
        roles.add(roleClient);
        user.setRoles(roles);

        User saved = userRepository.save(user);
        return userMapper.toDTO(saved);
    }

    @Override
    public AuthResponse signin(SigninRequest request) {
        String email = normalizeEmail(request.getEmail());
        Authentication authentication;
        try {
            // Verification email + mot de passe par DaoAuthenticationProvider (BCrypt)
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, request.getPassword()));
        } catch (AuthenticationException ex) {
            // Message generique pour ne pas reveler si l'email existe ou non
            throw new InvalidCredentialsException("Email ou mot de passe incorrect");
        }

        // Spring Security 7 ajoute une autorite technique FACTOR_PASSWORD en plus des roles :
        // on ne conserve que les vrais roles applicatifs (ROLE_ADMIN, ROLE_CLIENT) dans le JWT.
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority != null && authority.startsWith("ROLE_"))
                .sorted()
                .toList();

        Instant now = Instant.now();
        Instant expiration = now.plusSeconds(jwtExpiration);

        // Contenu (payload) du JWT : l'email est le subject et un claim dedie
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("security-service")
                .issuedAt(now)
                .expiresAt(expiration)
                .subject(email)
                .claim("email", email)
                .claim("roles", roles)
                .build();

        // En-tete : signature HMAC-SHA512
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS512).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        return AuthResponse.builder()
                .token(token)
                .type("Bearer")
                .email(email)
                .roles(roles)
                .expiresIn(jwtExpiration)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public UserDTO profile(String email) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : " + email));
        return userMapper.toDTO(user);
    }

    /** Normalise l'email (suppression des espaces et passage en minuscules). */
    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
