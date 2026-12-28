package tn.epi.energie.simulator.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import tn.epi.energie.simulator.dto.ReleveRequest;
import tn.epi.energie.simulator.dto.ReleveResponse;

/**
 * Client OpenFeign vers reading-service (resolu par Eureka et LoadBalancer).
 * Utilise l'endpoint interne POST /internal/releves, non expose par la Gateway,
 * pour enregistrer les releves simules sans jeton JWT.
 */
@FeignClient(name = "reading-service")
public interface ReleveClient {

    @PostMapping("/internal/releves")
    ReleveResponse create(@RequestBody ReleveRequest request);
}
