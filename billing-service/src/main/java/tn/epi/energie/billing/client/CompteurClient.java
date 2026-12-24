package tn.epi.energie.billing.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.epi.energie.billing.dto.CompteurInfoResponse;

/**
 * Client OpenFeign vers meter-service pour obtenir la reference du compteur
 * et l'email du client au moment de generer la facture.
 */
@FeignClient(name = "meter-service")
public interface CompteurClient {

    @GetMapping("/internal/compteurs/{id}")
    CompteurInfoResponse getCompteur(@PathVariable("id") Long id);
}
