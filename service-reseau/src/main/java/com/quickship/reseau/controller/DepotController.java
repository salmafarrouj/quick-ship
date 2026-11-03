package com.quickship.reseau.controller;

import com.quickship.reseau.dto.DepotRequest;
import com.quickship.reseau.dto.DepotResponse;
import com.quickship.reseau.service.DepotService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * API REST des dépôts logistiques.
 */
@RestController
@RequestMapping("/api/depots")
@RequiredArgsConstructor
public class DepotController {

    private final DepotService depotService;

    /** GET /api/depots (option : ?ville=Casablanca) */
    @GetMapping
    public List<DepotResponse> findAll(@RequestParam(required = false) String ville) {
        return depotService.findAll(ville);
    }

    /** GET /api/depots/{id} */
    @GetMapping("/{id}")
    public DepotResponse findById(@PathVariable Long id) {
        return depotService.findById(id);
    }

    /** POST /api/depots → 201 Created */
    @PostMapping
    public ResponseEntity<DepotResponse> create(@Valid @RequestBody DepotRequest request) {
        DepotResponse created = depotService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    /** PUT /api/depots/{id} */
    @PutMapping("/{id}")
    public DepotResponse update(@PathVariable Long id,
                                @Valid @RequestBody DepotRequest request) {
        return depotService.update(id, request);
    }

    /** DELETE /api/depots/{id} → 204 No Content */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        depotService.delete(id);
        return ResponseEntity.noContent().build();
    }
}