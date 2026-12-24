package tn.epi.energie.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Filtre global de la Gateway qui propage l'identite de l'utilisateur aux
 * microservices metier.
 *
 * <p>Securite : les en-tetes X-User-Email et X-User-Roles envoyes par le client
 * sont toujours supprimes. Si un JWT valide est present, ils sont reinjectes
 * a partir des claims du jeton (email/subject et roles). Les services metier
 * peuvent ainsi filtrer les donnees par client sans valider le JWT eux-memes.</p>
 */
@Component
public class UserHeadersFilter implements GlobalFilter, Ordered {

    public static final String EMAIL_HEADER = "X-User-Email";
    public static final String ROLES_HEADER = "X-User-Roles";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 1. Supprime toujours les en-tetes fournis par le client (anti-usurpation)
        ServerWebExchange cleaned = exchange.mutate()
                .request(request -> request.headers(headers -> {
                    headers.remove(EMAIL_HEADER);
                    headers.remove(ROLES_HEADER);
                }))
                .build();

        // 2. Si l'utilisateur est authentifie par JWT, injecte email et roles
        return cleaned.getPrincipal()
                .filter(JwtAuthenticationToken.class::isInstance)
                .cast(JwtAuthenticationToken.class)
                .map(authentication -> {
                    String email = authentication.getToken().getClaimAsString("email");
                    if (email == null || email.isBlank()) {
                        email = authentication.getToken().getSubject();
                    }
                    List<String> roles = authentication.getToken().getClaimAsStringList("roles");
                    String emailValue = email;
                    String rolesValue = roles == null ? "" : String.join(",", roles);
                    return cleaned.mutate()
                            .request(request -> request.headers(headers -> {
                                if (emailValue != null && !emailValue.isBlank()) {
                                    headers.set(EMAIL_HEADER, emailValue);
                                }
                                if (!rolesValue.isBlank()) {
                                    headers.set(ROLES_HEADER, rolesValue);
                                }
                            }))
                            .build();
                })
                .defaultIfEmpty(cleaned)
                .flatMap(chain::filter);
    }

    @Override
    public int getOrder() {
        // Execute tot dans la chaine de filtres, avant le routage vers le service cible
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
