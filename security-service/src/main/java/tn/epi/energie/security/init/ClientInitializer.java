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
 * Initialise le compte client de demonstration au premier demarrage s'il n'existe pas.
 *
 * <p>Les donnees de demonstration des autres services (compteurs, releves,
 * factures) referencent l'email {@code client@energie.tn}. Ce compte est donc
 * cree cote serveur a partir des proprietes {@code app.security.client-email}
 * et {@code app.security.client-password} du Config Server, avec le role
 * {@code ROLE_CLIENT} et un mot de passe hache en BCrypt. Aucun endpoint de
 * gestion des utilisateurs n'est expose.</p>
 */
@Component
public class ClientInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ClientInitializer.class);
    private static final String ROLE_CLIENT = "ROLE_CLIENT";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String clientEmail;
    private final String clientPassword;

    public ClientInitializer(UserRepository userRepository,
                             RoleRepository roleRepository,
                             PasswordEncoder passwordEncoder,
                             @Value("${app.security.client-email:client@energie.tn}") String clientEmail,
                             @Value("${app.security.client-password:Client@12345}") String clientPassword) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.clientEmail = clientEmail;
        this.clientPassword = clientPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        String email = clientEmail.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.info("Compte client de demonstration deja present : {}", email);
            return;
        }

        Role roleClient = roleRepository.findByNom(ROLE_CLIENT)
                .orElseThrow(() -> new IllegalStateException("Le role " + ROLE_CLIENT + " est absent de la base"));

        User client = new User();
        client.setEmail(email);
        client.setPassword(passwordEncoder.encode(clientPassword));
        client.setEnabled(true);
        client.setDateCreation(LocalDateTime.now());
        Set<Role> roles = new HashSet<>();
        roles.add(roleClient);
        client.setRoles(roles);

        userRepository.save(client);
        log.info("Compte client de demonstration initialise : {}", email);
    }
}
