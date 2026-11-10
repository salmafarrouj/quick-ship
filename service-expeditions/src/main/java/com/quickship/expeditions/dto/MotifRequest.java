package com.quickship.expeditions.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Motif d'un retour ou d'une perte de colis.
 */
public record MotifRequest(

        @NotBlank(message = "Le motif est obligatoire")
        @Size(max = 300, message = "Le motif ne doit pas dépasser 300 caractères")
        String motif
) {
}