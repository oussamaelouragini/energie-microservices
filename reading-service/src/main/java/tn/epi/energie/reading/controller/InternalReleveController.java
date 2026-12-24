package tn.epi.energie.reading.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.epi.energie.reading.dto.ConsommationPeriodeResponse;
import tn.epi.energie.reading.service.IReleveService;

import java.time.LocalDate;

/**
 * Controleur interne consomme par billing-service via OpenFeign.
 * Le prefixe /internal n'est pas route par la Gateway.
 */
@RestController
@RequestMapping("/internal/releves")
@Tag(name = "Interne - Releves", description = "Endpoints internes pour OpenFeign")
public class InternalReleveController {

    private final IReleveService releveService;

    public InternalReleveController(IReleveService releveService) {
        this.releveService = releveService;
    }

    @GetMapping("/compteur/{compteurId}/periode")
    @Operation(summary = "Consommation totale d'un compteur sur une periode")
    public ConsommationPeriodeResponse consommationPeriode(
            @PathVariable Long compteurId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        return releveService.consommationPeriode(compteurId, debut, fin);
    }
}
