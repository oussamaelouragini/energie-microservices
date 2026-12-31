package tn.epi.energie.meter.controller;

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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.epi.energie.meter.dto.CompteurRequest;
import tn.epi.energie.meter.dto.CompteurResponse;
import tn.epi.energie.meter.exception.AccessDeniedException;
import tn.epi.energie.meter.service.ICompteurService;

import java.util.Arrays;

/**
 * Controleur REST public des compteurs, expose via la Gateway sous /api/compteurs.
 *
 * <p>L'authentification et le controle des roles sont assures par la Gateway,
 * qui transmet l'email de l'utilisateur (X-User-Email) et ses roles
 * (X-User-Roles). Un client ne voit que ses propres compteurs ; un admin voit
 * et gere tous les compteurs.</p>
 */
@RestController
@RequestMapping("/api/compteurs")
@Tag(name = "Compteurs", description = "Gestion des compteurs d'energie")
public class CompteurController {

    private final ICompteurService compteurService;

    public CompteurController(ICompteurService compteurService) {
        this.compteurService = compteurService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un compteur (ADMIN)")
    public CompteurResponse create(@Valid @RequestBody CompteurRequest request,
                                   @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        requireAdmin(roles);
        return compteurService.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les compteurs (ADMIN : tous, CLIENT : les siens)")
    public Page<CompteurResponse> findAll(
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Roles", required = false) String roles,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = buildPageable(page, size);
        if (isAdmin(roles)) {
            return compteurService.findAll(pageable);
        }
        return compteurService.findByEmailClient(requireEmail(userEmail), pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un compteur (ADMIN ou CLIENT proprietaire)")
    public CompteurResponse findById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        return compteurService.findById(id, userEmail, isAdmin(roles));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un compteur (ADMIN)")
    public CompteurResponse update(@PathVariable Long id,
                                   @Valid @RequestBody CompteurRequest request,
                                   @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        requireAdmin(roles);
        return compteurService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un compteur (ADMIN ou CLIENT proprietaire)")
    public void delete(@PathVariable Long id,
                       @RequestHeader(value = "X-User-Email", required = false) String userEmail,
                       @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        compteurService.delete(id, userEmail, isAdmin(roles));
    }

    private Pageable buildPageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PageRequest.of(safePage, safeSize, Sort.by("id").ascending());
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
        return email;
    }
}
