package tn.epi.energie.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Configuration de la securite reactive de la Gateway (inspiree du TP4/TP8,
 * adaptee a Spring Security 7 et WebFlux).
 *
 * <p>Responsabilites :</p>
 * <ul>
 *   <li>valider la signature HS512 et l'expiration du JWT emis par security-service ;</li>
 *   <li>extraire les roles du claim "roles" (ROLE_ADMIN, ROLE_CLIENT) ;</li>
 *   <li>autoriser signup/signin et la sante sans jeton ;</li>
 *   <li>reserver les actions d'administration a ROLE_ADMIN et le reste aux
 *       utilisateurs authentifies ;</li>
 *   <li>retourner des reponses JSON claires 401 et 403.</li>
 * </ul>
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Value("${app.security.jwt-secret}")
    private String jwtSecret;

    /**
     * Decodeur reactif : verifie la signature HMAC-SHA512 avec la meme cle
     * secrete que security-service.
     */
    @Bean
    public ReactiveJwtDecoder reactiveJwtDecoder() {
        SecretKey key = new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
        return NimbusReactiveJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS512)
                .build();
    }

    /**
     * Convertit le claim "roles" du JWT en autorites Spring Security.
     */
    @Bean
    public Converter<Jwt, Mono<AbstractAuthenticationToken>> jwtAuthenticationConverter() {
        ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<String> roles = jwt.getClaimAsStringList("roles");
            if (roles == null) {
                return Flux.empty();
            }
            return Flux.fromIterable(roles)
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority(role));
        });
        return converter;
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http,
                                                         ReactiveJwtDecoder jwtDecoder,
                                                         Converter<Jwt, Mono<AbstractAuthenticationToken>> jwtAuthenticationConverter) {
        ServerAuthenticationEntryPoint unauthorizedHandler = (exchange, ex) ->
                writeError(exchange, HttpStatus.UNAUTHORIZED,
                        "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Jeton JWT absent ou invalide\"}");

        ServerAccessDeniedHandler accessDeniedHandler = (exchange, ex) ->
                writeError(exchange, HttpStatus.FORBIDDEN,
                        "{\"status\":403,\"error\":\"Forbidden\",\"message\":\"Acces refuse : role insuffisant\"}");

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .authorizeExchange(exchanges -> exchanges
                        // Pre-vol CORS
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Authentification publique
                        .pathMatchers(HttpMethod.POST, "/api/auth/signup", "/api/auth/signin").permitAll()
                        // Sante de la passerelle
                        .pathMatchers("/actuator/health", "/actuator/info").permitAll()
                        // Interface web statique servie par la Gateway (meme origine que l'API, sans JWT).
                        // Fichiers a la racine uniquement : les chemins /api/** restent proteges.
                        .pathMatchers(HttpMethod.GET,
                                "/", "/index.html", "/app.js", "/style.css", "/favicon.ico",
                                "/*.html", "/*.css", "/*.js", "/*.ico", "/*.png", "/*.svg",
                                "/*.jpg", "/*.jpeg", "/*.gif", "/*.webp", "/*.woff", "/*.woff2").permitAll()
                        // Actions d'administration des services metier
                        .pathMatchers(HttpMethod.POST, "/api/compteurs/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/compteurs/**").hasRole("ADMIN")
                        // Suppression des donnees metier : admin ou client proprietaire
                        // (le controle d'appartenance est fait dans chaque service metier)
                        .pathMatchers(HttpMethod.DELETE, "/api/compteurs/**", "/api/releves/**",
                                "/api/notifications/**", "/api/factures/**").hasAnyRole("ADMIN", "CLIENT")
                        .pathMatchers(HttpMethod.POST, "/api/releves/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/factures/generer").hasRole("ADMIN")
                        // Simulation du compteur numerique : consultation du statut en lecture seule
                        // autorisee aux administrateurs et aux clients (panneau client sans pilotage)
                        .pathMatchers(HttpMethod.GET, "/api/simulateur/statut").hasAnyRole("ADMIN", "CLIENT")
                        // Pilotage du simulateur (demarrer, arreter, releves, depassement) reserve aux administrateurs
                        .pathMatchers("/api/simulateur/**").hasRole("ADMIN")
                        // Paiement d'une facture et lecture d'une notification : admin ou client proprietaire
                        .pathMatchers(HttpMethod.PATCH, "/api/factures/*/payer").hasAnyRole("ADMIN", "CLIENT")
                        .pathMatchers(HttpMethod.PATCH, "/api/notifications/*/lue").hasAnyRole("ADMIN", "CLIENT")
                        // Tout le reste (consultations, profil) exige un JWT valide
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .jwtDecoder(jwtDecoder)
                                .jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(unauthorizedHandler)
                        .accessDeniedHandler(accessDeniedHandler))
                .build();
    }

    private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String json) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }
}
