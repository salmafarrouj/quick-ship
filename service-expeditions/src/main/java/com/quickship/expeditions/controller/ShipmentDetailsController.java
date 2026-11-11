package com.quickship.expeditions.controller;

import com.quickship.expeditions.dto.ShipmentDetailsResponse;
import com.quickship.expeditions.service.ShipmentDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST de consultation enrichie d'un colis.
 */
@RestController
@RequestMapping("/api/shipments")
@RequiredArgsConstructor
public class ShipmentDetailsController {

    private final ShipmentDetailsService detailsService;

    /** GET /api/shipments/{id}/details : colis + expéditeur + tournée + suivi + réclamations */
    @GetMapping("/{id}/details")
    public ShipmentDetailsResponse parId(@PathVariable Long id) {
        return detailsService.parId(id);
    }

    /** GET /api/shipments/suivi/{numeroSuivi}/details : la même chose, par numéro de suivi */
    @GetMapping("/suivi/{numeroSuivi}/details")
    public ShipmentDetailsResponse parNumeroSuivi(@PathVariable String numeroSuivi) {
        return detailsService.parNumeroSuivi(numeroSuivi);
    }
}