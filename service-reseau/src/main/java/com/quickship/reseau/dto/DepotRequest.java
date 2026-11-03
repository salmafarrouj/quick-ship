package com.quickship.reseau.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Données envoyées par le client pour créer ou modifier un dépôt.
 */
public record DepotRequest(

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
        String nom,

        @NotBlank(message = "La ville est obligatoire")
        @Size(max = 100, message = "La ville ne doit pas dépasser 100 caractères")
        String ville,

        @NotNull(message = "La capacité est obligatoire")
        @Positive(message = "La capacité doit être strictement positive")
        Integer capacite
) {
}