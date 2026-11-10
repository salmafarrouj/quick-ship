package com.quickship.expeditions.controller;

import com.quickship.expeditions.dto.ShipmentRequest;
import com.quickship.expeditions.dto.ShipmentResponse;
import com.quickship.expeditions.entity.StatutColis;
import com.quickship.expeditions.service.ShipmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * API REST des colis.
 */
@RestController
@RequestMapping("/api/shipments")
@RequiredArgsConstructor
public class ShipmentController {

    private final ShipmentService shipmentService;

    /** GET /api/shipments (options : ?customerId=1&statut=EN_ATTENTE) */
    @GetMapping
    public List<ShipmentResponse> findAll(@RequestParam(required = false) Long customerId,
                                          @RequestParam(required = false) StatutColis statut) {
        return shipmentService.findAll(customerId, statut);
    }

    /** GET /api/shipments/{id} */
    @GetMapping("/{id}")
    public ShipmentResponse findById(@PathVariable Long id) {
        return shipmentService.findById(id);
    }

    /** GET /api/shipments/suivi/{numeroSuivi} : suivre un colis par son numéro */
    @GetMapping("/suivi/{numeroSuivi}")
    public ShipmentResponse findByNumeroSuivi(@PathVariable String numeroSuivi) {
        return shipmentService.findByNumeroSuivi(numeroSuivi);
    }

    /** POST /api/shipments → 201 Created */
    @PostMapping
    public ResponseEntity<ShipmentResponse> create(@Valid @RequestBody ShipmentRequest request) {
        ShipmentResponse created = shipmentService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }
}