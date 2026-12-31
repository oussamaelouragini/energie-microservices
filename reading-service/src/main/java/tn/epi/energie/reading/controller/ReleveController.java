package tn.epi.energie.reading.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.epi.energie.reading.dto.ReleveRequest;
import tn.epi.energie.reading.dto.ReleveResponse;
import tn.epi.energie.reading.exception.AccessDeniedException;
import tn.epi.energie.reading.service.IReleveService;

import java.util.Arrays;

/**
 * Controleur REST public des releves, expose via la Gateway sous /api/releves.
 */
@RestController
@RequestMapping("/api/releves")
@Tag(name = "Releves", description = "Gestion des releves de consommation")
public class ReleveController {

    private final IReleveService releveService;

    public ReleveController(IReleveService releveService) {
        this.releveService = releveService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un releve (ADMIN) et publier une alerte si le seuil est depasse")
    public ReleveResponse create(@Valid @RequestBody ReleveRequest request,
                                 @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        requireAdmin(roles);
        return releveService.create(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un releve (ADMIN ou CLIENT proprietaire)")
    public void delete(@PathVariable Long id,
                       @RequestHeader(value = "X-User-Email", required = false) String userEmail,
                       @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        releveService.delete(id, userEmail, isAdmin(roles));
    }

    @GetMapping
    @Operation(summary = "Lister les releves (filtres optionnels compteurId et depassement)")
    public Page<ReleveResponse> findAll(
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Roles", required = false) String roles,
            @RequestParam(required = false) Long compteurId,
            @RequestParam(required = false) Boolean depassement,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = buildPageable(page, size);
        String emailFilter = isAdmin(roles) ? null : requireEmail(userEmail);
        return releveService.search(compteurId, depassement, emailFilter, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un releve (ADMIN ou CLIENT proprietaire)")
    public ReleveResponse findById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        return releveService.findById(id, userEmail, isAdmin(roles));
    }

    @GetMapping("/compteur/{compteurId}")
    @Operation(summary = "Historique des releves d'un compteur")
    public Page<ReleveResponse> findByCompteur(
            @PathVariable Long compteurId,
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Roles", required = false) String roles,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return releveService.findByCompteur(compteurId, userEmail, isAdmin(roles),
                buildPageable(page, size));
    }

    @GetMapping("/compteur/{compteurId}/dernier")
    @Operation(summary = "Dernier releve d'un compteur")
    public ReleveResponse findDernier(
            @PathVariable Long compteurId,
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        return releveService.findDernierByCompteur(compteurId, userEmail, isAdmin(roles));
    }

    private Pageable buildPageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PageRequest.of(safePage, safeSize,
                Sort.by(Sort.Order.desc("dateReleve"), Sort.Order.desc("id")));
    }

    private boolean isAdmin(String roles) {
        if (roles == null) {
            return false;
        }
        return Arrays.stream(roles.split(","))
                .map(String::trim)
                .anyMatch("ROLE_ADMIN"::equalsIgnoreCase);
    }

    private void requireAdmin(String roles) {
        if (!isAdmin(roles)) {
            throw new AccessDeniedException("Action reservee aux administrateurs");
        }
    }

    private String requireEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Utilisateur non authentifie");
        }
        return email.trim();
    }
}
