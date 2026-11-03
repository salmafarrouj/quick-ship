package com.quickship.reseau.service;

import com.quickship.reseau.dto.RouteRequest;
import com.quickship.reseau.dto.RouteResponse;
import com.quickship.reseau.entity.Route;
import com.quickship.reseau.exception.ResourceNotFoundException;
import com.quickship.reseau.repository.RouteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Logique métier des tournées.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class RouteService {

    private final RouteRepository routeRepository;

    /** Liste les tournées, avec filtres optionnels. */
    @Transactional(readOnly = true)
    public List<RouteResponse> search(String villeDepart, String villeArrivee, LocalDate dateDepart) {
        return routeRepository.search(blankToNull(villeDepart), blankToNull(villeArrivee), dateDepart)
                .stream()
                .map(RouteResponse::fromEntity)
                .toList();
    }

    /** Renvoie une tournée par son id, ou une erreur 404. */
    @Transactional(readOnly = true)
    public RouteResponse findById(Long id) {
        return RouteResponse.fromEntity(getRouteOrThrow(id));
    }

    /** Crée une nouvelle tournée. */
    public RouteResponse create(RouteRequest request) {
        Route route = new Route();
        applyRequest(route, request);
        return RouteResponse.fromEntity(routeRepository.save(route));
    }

    /** Modifie une tournée existante. */
    public RouteResponse update(Long id, RouteRequest request) {
        Route route = getRouteOrThrow(id);
        applyRequest(route, request);
        return RouteResponse.fromEntity(routeRepository.save(route));
    }

    /** Supprime une tournée. */
    public void delete(Long id) {
        routeRepository.delete(getRouteOrThrow(id));
    }

    /** Copie les données du DTO dans l'entité (utilisé par create et update). */
    private void applyRequest(Route route, RouteRequest request) {
        route.setNom(request.nom().trim());
        route.setVilleDepart(request.villeDepart().trim());
        route.setVilleArrivee(request.villeArrivee().trim());
        route.setDateDepart(request.dateDepart());
        route.setDureeEstimee(request.dureeEstimee());
        route.setCapaciteColis(request.capaciteColis());
    }

    private Route getRouteOrThrow(Long id) {
        return routeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Tournée introuvable avec l'id " + id));
    }

    /** Un filtre vide ("") est traité comme absent. */
    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}