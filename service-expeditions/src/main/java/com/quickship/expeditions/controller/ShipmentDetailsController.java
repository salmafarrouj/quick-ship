package com.quickship.expeditions.controller;

import com.quickship.expeditions.dto.ColisVueResponse;
import com.quickship.expeditions.service.ShipmentDetailsService;
import com.quickship.expeditions.vue.ProjectionColis;
import com.quickship.expeditions.vue.ProjectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * V8.2 (CQRS) : API de LECTURE, servie par la vue colis_vue (aucun appel Feign).
 */
@RestController
@RequestMapping("/api/shipments")
@RequiredArgsConstructor
public class ShipmentDetailsController {

    private final ShipmentDetailsService detailsService;
    private final ProjectionService projectionService;
    private final ProjectionColis projectionColis;

    /** GET /api/shipments/{id}/details : le colis tel que le voit la vue (client, tournée, statut, motif) */
    @GetMapping("/{id}/details")
    public ColisVueResponse parId(@PathVariable Long id) {
        return detailsService.parId(id);
    }

    /** GET /api/shipments/suivi/{numeroSuivi}/details : la même chose, par numéro de suivi */
    @GetMapping("/suivi/{numeroSuivi}/details")
    public ColisVueResponse parNumeroSuivi(@PathVariable String numeroSuivi) {
        return detailsService.parNumeroSuivi(numeroSuivi);
    }

    /** GET /api/shipments/vue?customerId=1 : tous les colis d'un client, depuis la vue */
    @GetMapping("/vue")
    public List<ColisVueResponse> parClient(@RequestParam Long customerId) {
        return detailsService.parClient(customerId);
    }

    /**
     * POST /api/shipments/vue/reconstruction (test 6) : remet les vues à zéro puis replace la projection
     * au DÉBUT des topics. Elle relit tous les faits et reconstruit la vue ; la garde d'ordre évite tout recul.
     */
    @PostMapping("/vue/reconstruction")
    public Map<String, Object> reconstruire() {
        int vues = projectionService.reinitialiser();
        projectionColis.seekToBeginning();
        return Map.of("vuesReinitialisees", vues, "projection", "relecture des topics depuis le début");
    }
}
