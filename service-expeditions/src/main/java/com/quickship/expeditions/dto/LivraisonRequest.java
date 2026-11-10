package com.quickship.expeditions.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Preuve de livraison : la personne qui a réceptionné le colis.
 */
public record LivraisonRequest(

        @NotBlank(message = "Le nom du réceptionnaire est obligatoire (preuve de livraison)")
        @Size(max = 100, message = "Le nom du réceptionnaire ne doit pas dépasser 100 caractères")
        String receptionnaire,

        @Size(max = 300, message = "Le commentaire ne doit pas dépasser 300 caractères")
        String commentaire
) {
}