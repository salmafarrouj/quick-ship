package com.quickship.expeditions.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Un jalon intermédiaire ajouté pendant le transport.
 */
public record JalonRequest(

        @NotBlank(message = "La localisation est obligatoire")
        @Size(max = 150, message = "La localisation ne doit pas dépasser 150 caractères")
        String localisation,

        @Size(max = 500, message = "Le commentaire ne doit pas dépasser 500 caractères")
        String commentaire
) {
}