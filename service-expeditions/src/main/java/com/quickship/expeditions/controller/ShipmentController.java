package com.quickship.expeditions.controller;

import com.quickship.expeditions.dto.MotifRequest;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Optional;

/**
 * API REST des colis.
 */
@RestController
@RequestMapping("/api/shipments")
@RequiredArgsConstructor
public class ShipmentController {

    /** V6 : en-tête envoyé par le client pour rendre la création idempotente (V8 : c'est aussi le correlationId). */
    public static final String EN_TETE_IDEMPOTENCE = "Idempotency-Key";

    private final ShipmentService shipmentService;

    /** GET /api/shipments (options : ?customerId=1&statut=CONFIRME) */
    @GetMapping
    public List<ShipmentResponse> findAll(@RequestParam(required = false) Long customerId,
                                          @RequestParam(required = false) StatutColis statut) {
        return shipmentService.findAll(customerId, statut);
    }

    /** GET /api/shipments/{id} : c'est ici que le client suit l'avancement de la saga */
    @GetMapping("/{id}")
    public ShipmentResponse findById(@PathVariable Long id) {
        return shipmentService.findById(id);
    }

    /** GET /api/shipments/suivi/{numeroSuivi} : suivre un colis par son numéro */
    @GetMapping("/suivi/{numeroSuivi}")
    public ShipmentResponse findByNumeroSuivi(@PathVariable String numeroSuivi) {
        return shipmentService.findByNumeroSuivi(numeroSuivi);
    }

    /**
     * POST /api/shipments
     * - V8 : 202 Accepted + Location : demande enregistrée EN_ATTENTE_CLIENT, la saga continue par Kafka
     * - 200 OK + Idempotent-Replay: true : même clé déjà traitée, colis existant renvoyé
     * - 409 : même clé utilisée pour une autre demande
     */
    @PostMapping
    public ResponseEntity<ShipmentResponse> create(
            @Valid @RequestBody ShipmentRequest request,
            @RequestHeader(value = EN_TETE_IDEMPOTENCE, required = false) String cleIdempotence) {

        String cle = (cleIdempotence == null || cleIdempotence.isBlank()) ? null : cleIdempotence.trim();

        // V6 : requête déjà traitée ? On renvoie le même colis, sans rien recréer ni republier.
        if (cle != null) {
            Optional<ShipmentResponse> dejaCree = shipmentService.findByCleIdempotence(cle, request);
            if (dejaCree.isPresent()) {
                return ResponseEntity.ok()
                        .header("Idempotent-Replay", "true")
                        .body(dejaCree.get());
            }
        }

        ShipmentResponse created = shipmentService.create(request, cle);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();

        return ResponseEntity.accepted().location(location).body(created);
    }

    /** V8 : POST /api/shipments/{id}/annulation : annule le colis (compensation : la place est libérée) */
    @PostMapping("/{id}/annulation")
    public ShipmentResponse annuler(@PathVariable Long id, @Valid @RequestBody MotifRequest request) {
        return shipmentService.annuler(id, request.motif());
    }
}
