package com.quickship.expeditions.client;

import java.time.LocalDate;

/**
 * Tournée telle que renvoyée par service-reseau.
 */
public record RouteDto(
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
}