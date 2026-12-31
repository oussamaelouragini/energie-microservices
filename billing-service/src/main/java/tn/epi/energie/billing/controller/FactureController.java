package tn.epi.energie.billing.controller;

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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.epi.energie.billing.dto.FactureRequest;
import tn.epi.energie.billing.dto.FactureResponse;
import tn.epi.energie.billing.entity.StatutFacture;
import tn.epi.energie.billing.exception.AccessDeniedException;
import tn.epi.energie.billing.service.IFactureService;

import java.util.Arrays;

/**
 * Controleur REST public des factures, expose via la Gateway sous /api/factures.
 */
@RestController
@RequestMapping("/api/factures")
@Tag(name = "Factures", description = "Generation, consultation et paiement des factures")
public class FactureController {

    private final IFactureService factureService;

    public FactureController(IFactureService factureService) {
        this.factureService = factureService;
    }

    @PostMapping("/generer")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Generer une facture sur une periode (ADMIN)")
    public FactureResponse generer(@Valid @RequestBody FactureRequest request,
                                   @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        requireAdmin(roles);
        return factureService.generer(request);
    }

    @GetMapping
    @Operation(summary = "Lister les factures (filtre statut optionnel)")
    public Page<FactureResponse> findAll(
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Roles", required = false) String roles,
            @RequestParam(required = false) StatutFacture statut,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = buildPageable(page, size);
        String emailFilter = isAdmin(roles) ? null : requireEmail(userEmail);
        return factureService.search(statut, emailFilter, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une facture (ADMIN ou CLIENT proprietaire)")
    public FactureResponse findById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        return factureService.findById(id, userEmail, isAdmin(roles));
    }

    @GetMapping("/compteur/{compteurId}")
    @Operation(summary = "Factures d'un compteur")
    public Page<FactureResponse> findByCompteur(
            @PathVariable Long compteurId,
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Roles", required = false) String roles,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return factureService.findByCompteur(compteurId, userEmail, isAdmin(roles),
                buildPageable(page, size));
    }

    @PatchMapping("/{id}/payer")
    @Operation(summary = "Payer une facture (ADMIN ou CLIENT proprietaire)")
    public FactureResponse payer(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        return factureService.payer(id, userEmail, isAdmin(roles));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une facture (ADMIN ou CLIENT proprietaire)")
    public void delete(@PathVariable Long id,
                       @RequestHeader(value = "X-User-Email", required = false) String userEmail,
                       @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        factureService.delete(id, userEmail, isAdmin(roles));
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
        return email.trim();
    }
}
