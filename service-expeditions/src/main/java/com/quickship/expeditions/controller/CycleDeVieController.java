package com.quickship.expeditions.controller;

import com.quickship.expeditions.dto.JalonRequest;
import com.quickship.expeditions.dto.LivraisonRequest;
import com.quickship.expeditions.dto.MotifRequest;
import com.quickship.expeditions.dto.ShipmentResponse;
import com.quickship.expeditions.service.CycleDeVieService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST du cycle de vie d'un colis.
 */
@RestController
@RequestMapping("/api/shipments")
@RequiredArgsConstructor
public class CycleDeVieController {

    private final CycleDeVieService cycleDeVieService;

    /** POST /api/shipments/{id}/depart : EN_ATTENTE → EN_TRANSIT */
    @PostMapping("/{id}/depart")
    public ShipmentResponse depart(@PathVariable Long id) {
        return cycleDeVieService.depart(id);
    }

    /** POST /api/shipments/{id}/jalons : jalon intermédiaire (EN_TRANSIT) */
    @PostMapping("/{id}/jalons")
    public ShipmentResponse ajouterJalon(@PathVariable Long id, @Valid @RequestBody JalonRequest request) {
        return cycleDeVieService.ajouterJalon(id, request);
    }

    /** POST /api/shipments/{id}/livraison : EN_TRANSIT → LIVRE (avec preuve) */
    @PostMapping("/{id}/livraison")
    public ShipmentResponse livrer(@PathVariable Long id, @Valid @RequestBody LivraisonRequest request) {
        return cycleDeVieService.livrer(id, request);
    }

    /** POST /api/shipments/{id}/retour : EN_TRANSIT → RETOUR */
    @PostMapping("/{id}/retour")
    public ShipmentResponse retourner(@PathVariable Long id, @Valid @RequestBody MotifRequest request) {
        return cycleDeVieService.retourner(id, request);
    }

    /** POST /api/shipments/{id}/perte : EN_TRANSIT → PERDU */
    @PostMapping("/{id}/perte")
    public ShipmentResponse declarerPerte(@PathVariable Long id, @Valid @RequestBody MotifRequest request) {
        return cycleDeVieService.declarerPerte(id, request);
    }
}