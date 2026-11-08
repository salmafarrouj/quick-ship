package com.quickship.reseau.dto;

import com.quickship.reseau.entity.Route;

import java.time.LocalDate;

/**
 * Données renvoyées au client pour une tournée.
 */
public record RouteResponse(
        Long id,
        String nom,
        String villeDepart,
        String villeArrivee,
        LocalDate dateDepart,
        int dureeEstimee,
        int capaciteColis,
        int colisReserves,
        int placesDisponibles
) {

    /** Convertit une entité Route en DTO de réponse. */
    public static RouteResponse fromEntity(Route route) {
        return new RouteResponse(
                route.getId(),
                route.getNom(),
                route.getVilleDepart(),
                route.getVilleArrivee(),
                route.getDateDepart(),
                route.getDureeEstimee(),
                route.getCapaciteColis(),
                route.getColisReserves(),
                route.getPlacesDisponibles()
        );
    }
}