package com.quickship.reseau.dto;

import com.quickship.reseau.entity.Depot;

/**
 * Données renvoyées au client pour un dépôt.
 */
public record DepotResponse(
        Long id,
        String nom,
        String ville,
        int capacite
) {

    /** Convertit une entité Depot en DTO de réponse. */
    public static DepotResponse fromEntity(Depot depot) {
        return new DepotResponse(
                depot.getId(),
                depot.getNom(),
                depot.getVille(),
                depot.getCapacite()
        );
    }
}