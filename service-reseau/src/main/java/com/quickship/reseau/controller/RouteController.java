package com.quickship.reseau.controller;

import com.quickship.reseau.dto.RouteRequest;
import com.quickship.reseau.dto.RouteResponse;
import com.quickship.reseau.service.RouteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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
import java.time.LocalDate;
import java.util.List;

/**
 * API REST des tournées.
 */
@RestController
@RequestMapping("/api/routes")
@RequiredArgsConstructor
public class RouteController {

    private final RouteService routeService;

    /** GET /api/routes (options : ?villeDepart=...&villeArrivee=...&dateDepart=2026-11-20) */
    @GetMapping
    public List<RouteResponse> search(
            @RequestParam(required = false) String villeDepart,
            @RequestParam(required = false) String villeArrivee,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDepart) {
        return routeService.search(villeDepart, villeArrivee, dateDepart);
    }

    /** GET /api/routes/{id} */
    @GetMapping("/{id}")
    public RouteResponse findById(@PathVariable Long id) {
        return routeService.findById(id);
    }

    /** POST /api/routes → 201 Created */
    @PostMapping
    public ResponseEntity<RouteResponse> create(@Valid @RequestBody RouteRequest request) {
        RouteResponse created = routeService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    /** PUT /api/routes/{id} */
    @PutMapping("/{id}")
    public RouteResponse update(@PathVariable Long id,
                                @Valid @RequestBody RouteRequest request) {
        return routeService.update(id, request);
    }

    /** DELETE /api/routes/{id} → 204 No Content */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        routeService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** V4 : POST /api/routes/{id}/reservations → réserve une place (200 ou 409) */
    @PostMapping("/{id}/reservations")
    public RouteResponse reserverPlace(@PathVariable Long id) {
        return routeService.reserverPlace(id);
    }

    /** V4 : DELETE /api/routes/{id}/reservations → libère une place (200 ou 409) */
    @DeleteMapping("/{id}/reservations")
    public RouteResponse libererPlace(@PathVariable Long id) {
        return routeService.libererPlace(id);
    }
}