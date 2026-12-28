package tn.epi.energie.simulator.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.epi.energie.simulator.dto.CompteurInfoResponse;

/**
 * Client OpenFeign vers meter-service (resolu par Eureka et LoadBalancer).
 * Permet de verifier l'existence d'un compteur et de recuperer son seuil
 * d'alerte avant de forcer un depassement.
 */
@FeignClient(name = "meter-service")
public interface CompteurClient {

    @GetMapping("/internal/compteurs/{id}")
    CompteurInfoResponse getCompteur(@PathVariable("id") Long id);
}
