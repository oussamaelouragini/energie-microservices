package tn.epi.energie.reading.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.epi.energie.reading.dto.ConsommationPeriodeResponse;
import tn.epi.energie.reading.dto.ReleveRequest;
import tn.epi.energie.reading.dto.ReleveResponse;
import tn.epi.energie.reading.service.IReleveService;

import java.time.LocalDate;

/**
 * Controleur interne consomme par billing-service et meter-simulator via OpenFeign.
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

    /**
     * Cree un releve pour le compte d'un service interne (meter-simulator).
     * Le seuil est verifie aupres de meter-service et l'evenement RabbitMQ est
     * publie si la valeur depasse le seuil d'alerte, comme pour l'API publique.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un releve depuis un service interne (meter-simulator)")
    public ReleveResponse creer(@Valid @RequestBody ReleveRequest request) {
        return releveService.create(request);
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
