package com.quickship.clients.controller;

import com.quickship.clients.dto.ClaimRequest;
import com.quickship.clients.dto.ClaimResponse;
import com.quickship.clients.entity.StatutClaim;
import com.quickship.clients.service.ClaimService;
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
 * API REST des réclamations.
 */
@RestController
@RequestMapping("/api/claims")
@RequiredArgsConstructor
public class ClaimController {

    private final ClaimService claimService;

    /** GET /api/claims (options : ?customerId=1&shipmentId=2&statut=OUVERTE) */
    @GetMapping
    public List<ClaimResponse> search(@RequestParam(required = false) Long customerId,
                                      @RequestParam(required = false) Long shipmentId,
                                      @RequestParam(required = false) StatutClaim statut) {
        return claimService.search(customerId, shipmentId, statut);
    }

    /** GET /api/claims/{id} */
    @GetMapping("/{id}")
    public ClaimResponse findById(@PathVariable Long id) {
        return claimService.findById(id);
    }

    /** POST /api/claims → 201 Created */
    @PostMapping
    public ResponseEntity<ClaimResponse> create(@Valid @RequestBody ClaimRequest request) {
        ClaimResponse created = claimService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    /** POST /api/claims/{id}/acceptation : OUVERTE → ACCEPTEE */
    @PostMapping("/{id}/acceptation")
    public ClaimResponse accepter(@PathVariable Long id) {
        return claimService.accepter(id);
    }

    /** POST /api/claims/{id}/rejet : OUVERTE → REJETEE */
    @PostMapping("/{id}/rejet")
    public ClaimResponse rejeter(@PathVariable Long id) {
        return claimService.rejeter(id);
    }
}