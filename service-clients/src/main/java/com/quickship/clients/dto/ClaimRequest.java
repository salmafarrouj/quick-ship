package com.quickship.clients.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Données pour ouvrir une réclamation.
 * Le client, le montant et le statut sont déterminés par le serveur à partir du colis.
 */
public record ClaimRequest(

        @NotNull(message = "Le colis (shipmentId) est obligatoire")
        @Positive(message = "shipmentId doit être un identifiant positif")
        Long shipmentId,

        @NotBlank(message = "La description est obligatoire")
        @Size(max = 500, message = "La description ne doit pas dépasser 500 caractères")
        String description
) {
}