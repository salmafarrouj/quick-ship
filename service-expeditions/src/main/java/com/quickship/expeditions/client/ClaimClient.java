package com.quickship.expeditions.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Appels REST vers les réclamations de service-clients.
 * contextId est obligatoire : CustomerClient vise déjà le même service "service-clients".
 */
@FeignClient(name = "service-clients", contextId = "claimClient", path = "/api/claims")
public interface ClaimClient {

    /** Ouvre une réclamation pour un colis (201, ou 409 si elle existe déjà). */
    @PostMapping
    ClaimDto ouvrir(@RequestBody NouvelleReclamationDto reclamation);

    /** Réclamations d'un colis (servira au colis enrichi, étape 7). */
    @GetMapping
    List<ClaimDto> findByShipmentId(@RequestParam("shipmentId") Long shipmentId);

    /** Données envoyées pour ouvrir une réclamation. */
    record NouvelleReclamationDto(Long shipmentId, String description) {
    }
}