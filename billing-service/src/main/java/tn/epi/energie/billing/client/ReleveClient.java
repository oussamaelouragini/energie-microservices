package tn.epi.energie.billing.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import tn.epi.energie.billing.dto.ConsommationPeriodeResponse;

import java.time.LocalDate;

/**
 * Client OpenFeign vers reading-service pour recuperer la consommation totale
 * d'un compteur sur une periode.
 */
@FeignClient(name = "reading-service")
public interface ReleveClient {

    @GetMapping("/internal/releves/compteur/{compteurId}/periode")
    ConsommationPeriodeResponse getConsommationPeriode(
            @PathVariable("compteurId") Long compteurId,
            @RequestParam("debut") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam("fin") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin);
}
