package com.quickship.reseau.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Données envoyées par le client pour créer ou modifier une tournée.
 */
public record RouteRequest(

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
        String nom,

        @NotBlank(message = "La ville de départ est obligatoire")
        @Size(max = 100, message = "La ville de départ ne doit pas dépasser 100 caractères")
        String villeDepart,

        @NotBlank(message = "La ville d'arrivée est obligatoire")
        @Size(max = 100, message = "La ville d'arrivée ne doit pas dépasser 100 caractères")
        String villeArrivee,

        @NotNull(message = "La date de départ est obligatoire")
        LocalDate dateDepart,

        @NotNull(message = "La durée estimée est obligatoire")
        @Positive(message = "La durée estimée doit être strictement positive (en heures)")
        Integer dureeEstimee,

        @NotNull(message = "La capacité en colis est obligatoire")
        @Positive(message = "La capacité en colis doit être strictement positive")
        Integer capaciteColis
) {

    /** Règle métier : une tournée relie deux villes différentes. */
    @AssertTrue(message = "La ville d'arrivée doit être différente de la ville de départ")
    public boolean isVillesDifferentes() {
        if (villeDepart == null || villeArrivee == null) {
            return true; // déjà signalé par @NotBlank
        }
        return !villeDepart.trim().equalsIgnoreCase(villeArrivee.trim());
    }
}