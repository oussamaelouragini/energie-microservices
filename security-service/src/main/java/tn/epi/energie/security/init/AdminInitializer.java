package tn.epi.energie.security.init;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.epi.energie.security.entity.Role;
import tn.epi.energie.security.entity.User;
import tn.epi.energie.security.repository.RoleRepository;
import tn.epi.energie.security.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Initialise le compte administrateur au premier demarrage s'il n'existe pas.
 *
 * <p>Aucun endpoint de gestion des utilisateurs ou des roles n'est expose
 * (seulement signup, signin, profile). Ce compte est donc cree cote serveur
 * a partir des proprietes {@code app.security.admin-email} et
 * {@code app.security.admin-password} du Config Server. Le mot de passe est
 * hache avec BCrypt avant stockage.</p>
 */
@Component
public class AdminInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);
    private static final String ROLE_ADMIN = "ROLE_ADMIN";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminInitializer(UserRepository userRepository,
                            RoleRepository roleRepository,
                            PasswordEncoder passwordEncoder,
                            @Value("${app.security.admin-email}") String adminEmail,
                            @Value("${app.security.admin-password}") String adminPassword) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        String email = adminEmail.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.info("Compte administrateur deja present : {}", email);
            return;
        }

        Role roleAdmin = roleRepository.findByNom(ROLE_ADMIN)
                .orElseThrow(() -> new IllegalStateException("Le role " + ROLE_ADMIN + " est absent de la base"));

        User admin = new User();
        admin.setEmail(email);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setEnabled(true);
        admin.setDateCreation(LocalDateTime.now());
        Set<Role> roles = new HashSet<>();
        roles.add(roleAdmin);
        admin.setRoles(roles);

        userRepository.save(admin);
        log.info("Compte administrateur initialise : {}", email);
    }
}
