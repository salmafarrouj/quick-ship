package com.quickship.expeditions.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * Appels REST vers service-reseau, trouvé par son nom dans Eureka.
 * V6 : protégés par Circuit Breaker + Timeout (+ Retry pour les GET), avec réponse de repli.
 */
@FeignClient(name = "service-reseau", path = "/api/routes",
        fallbackFactory = RouteClientFallbackFactory.class)
public interface RouteClient {

    @GetMapping("/{id}")
    RouteDto findById(@PathVariable("id") Long id);

    /** Réserve une place (409 si la tournée est pleine ou déjà partie). */
    @PostMapping("/{id}/reservations")
    RouteDto reserverPlace(@PathVariable("id") Long id);

    /** Libère une place (colis livré, retourné, perdu, ou compensation). */
    @DeleteMapping("/{id}/reservations")
    RouteDto libererPlace(@PathVariable("id") Long id);
}