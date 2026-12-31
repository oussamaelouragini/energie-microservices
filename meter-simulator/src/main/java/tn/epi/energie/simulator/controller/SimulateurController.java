package tn.epi.energie.simulator.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.epi.energie.simulator.dto.SimulateurStatutResponse;
import tn.epi.energie.simulator.exception.AccessDeniedException;
import tn.epi.energie.simulator.service.ISimulateurService;

import java.util.Arrays;

/**
 * Controleur REST du simulateur de compteur numerique, expose via la Gateway
 * sous /api/simulateur. Le statut est consultable en lecture seule par ROLE_ADMIN
 * et ROLE_CLIENT ; les actions de pilotage sont reservees a ROLE_ADMIN (verifie
 * par la Gateway et en defense en profondeur par ce controleur).
 */
@Validated
@RestController
@RequestMapping("/api/simulateur")
@Tag(name = "Simulateur", description = "Simulateur de compteur numerique (releves automatiques)")
public class SimulateurController {

    private final ISimulateurService simulateurService;

    public SimulateurController(ISimulateurService simulateurService) {
        this.simulateurService = simulateurService;
    }

    @GetMapping("/statut")
    @Operation(summary = "Statut courant de la simulation (lecture seule admin ou client)")
    public SimulateurStatutResponse statut(
            @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        requireAdminOrClient(roles);
        return simulateurService.statut();
    }

    @PostMapping("/demarrer")
    @Operation(summary = "Demarrer la simulation (releves automatiques a intervalle regulier)")
    public SimulateurStatutResponse demarrer(
            @RequestParam(required = false)
            @Positive(message = "L'identifiant du compteur doit etre positif") Long compteurId,
            @RequestParam(required = false)
            @Min(value = 1, message = "L'intervalle doit etre au moins egal a 1 seconde") Integer intervalleSecondes,
            @RequestParam(required = false)
            @Positive(message = "Le pas doit etre strictement positif") Double pas,
            @RequestParam(required = false)
            @PositiveOrZero(message = "La valeur initiale doit etre positive ou nulle") Double valeurInitiale,
            @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        requireAdmin(roles);
        return simulateurService.demarrer(compteurId, intervalleSecondes, pas, valeurInitiale);
    }

    @PostMapping("/arreter")
    @Operation(summary = "Arreter la simulation (les releves automatiques cessent)")
    public SimulateurStatutResponse arreter(
            @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        requireAdmin(roles);
        return simulateurService.arreter();
    }

    @PostMapping("/releve-immediat")
    @Operation(summary = "Envoyer immediatement un releve simule (valeur courante + pas)")
    public SimulateurStatutResponse releveImmediat(
            @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        requireAdmin(roles);
        return simulateurService.releveImmediat();
    }

    @PostMapping("/forcer-depassement")
    @Operation(summary = "Envoyer un releve dont la valeur depasse le seuil d'alerte du compteur")
    public SimulateurStatutResponse forcerDepassement(
            @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        requireAdmin(roles);
        return simulateurService.forcerDepassement();
    }

    private boolean hasRole(String roles, String roleAttendu) {
        if (roles == null) {
            return false;
        }
        return Arrays.stream(roles.split(","))
                .map(String::trim)
                .anyMatch(roleAttendu::equalsIgnoreCase);
    }

    private boolean isAdmin(String roles) {
        return hasRole(roles, "ROLE_ADMIN");
    }

    private void requireAdmin(String roles) {
        if (!isAdmin(roles)) {
            throw new AccessDeniedException("Action reservee aux administrateurs");
        }
    }

    private void requireAdminOrClient(String roles) {
        if (!isAdmin(roles) && !hasRole(roles, "ROLE_CLIENT")) {
            throw new AccessDeniedException("Consultation reservee aux utilisateurs authentifies");
        }
    }
}
