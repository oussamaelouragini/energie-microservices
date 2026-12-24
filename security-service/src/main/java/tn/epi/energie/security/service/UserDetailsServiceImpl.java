package tn.epi.energie.security.service;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.epi.energie.security.entity.Role;
import tn.epi.energie.security.entity.User;
import tn.epi.energie.security.repository.UserRepository;

import java.util.List;

/**
 * Charge un utilisateur Spring Security a partir de son email (connexion par email uniquement).
 * Utilise par DaoAuthenticationProvider lors de signin et pour alimenter le contexte de securite.
 */
@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    public UserDetailsServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Aucun utilisateur avec l'email : " + email));

        // Les roles sont deja charges par @EntityGraph dans le repository
        List<GrantedAuthority> authorities = user.getRoles().stream()
                .map(Role::getNom)
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority(role))
                .toList();

        // Le username Spring Security est l'email de l'utilisateur
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPassword())
                .disabled(!user.isEnabled())
                .authorities(authorities)
                .build();
    }
}
