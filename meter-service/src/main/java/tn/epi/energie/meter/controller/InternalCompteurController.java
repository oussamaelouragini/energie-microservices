package tn.epi.energie.meter.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.epi.energie.meter.dto.CompteurResponse;
import tn.epi.energie.meter.service.ICompteurService;

/**
 * Controleur interne consomme par les autres microservices via OpenFeign.
 * Le prefixe /internal n'est pas route par la Gateway.
 */
@RestController
@RequestMapping("/internal/compteurs")
@Tag(name = "Interne - Compteurs", description = "Endpoints internes pour OpenFeign")
public class InternalCompteurController {

    private final ICompteurService compteurService;

    public InternalCompteurController(ICompteurService compteurService) {
        this.compteurService = compteurService;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Informations internes d'un compteur (existence, seuil, email client)")
    public CompteurResponse getCompteur(@PathVariable Long id) {
        return compteurService.findByIdInternal(id);
    }
}
