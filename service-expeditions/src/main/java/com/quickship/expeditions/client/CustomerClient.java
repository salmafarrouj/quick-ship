package com.quickship.expeditions.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Appels REST vers service-clients, trouvé par son nom dans Eureka.
 * V6 : protégés par Circuit Breaker + Timeout (+ Retry pour les GET), avec réponse de repli.
 */
@FeignClient(name = "service-clients", path = "/api/customers",
        fallbackFactory = CustomerClientFallbackFactory.class)
public interface CustomerClient {

    @GetMapping("/{id}")
    CustomerDto findById(@PathVariable("id") Long id);

    /** 200 si le compte est ACTIF et peut payer le montant, 409 sinon. */
    @PostMapping("/{id}/verifications")
    CustomerDto verifierCredit(@PathVariable("id") Long id, @RequestBody MontantDto montant);

    /** Ajoute le montant d'un transport livré à l'encours du compte. */
    @PostMapping("/{id}/encours")
    CustomerDto augmenterEncours(@PathVariable("id") Long id, @RequestBody MontantDto montant);
}