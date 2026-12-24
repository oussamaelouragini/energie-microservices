package tn.epi.energie.reading.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.epi.energie.reading.dto.CompteurInfoResponse;

/**
 * Client OpenFeign vers meter-service (resolu par Eureka et LoadBalancer).
 * Utilise l'endpoint interne /internal/compteurs/{id}, non expose par la Gateway.
 */
@FeignClient(name = "meter-service")
public interface CompteurClient {

    @GetMapping("/internal/compteurs/{id}")
    CompteurInfoResponse getCompteur(@PathVariable("id") Long id);
}
