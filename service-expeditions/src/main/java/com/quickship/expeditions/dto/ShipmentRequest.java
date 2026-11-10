package com.quickship.expeditions.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Données envoyées par le client pour expédier un colis.
 * Le montant, le numéro de suivi et le statut sont calculés par le serveur.
 */
public record ShipmentRequest(

        @NotNull(message = "L'expéditeur (customerId) est obligatoire")
        @Positive(message = "customerId doit être un identifiant positif")
        Long customerId,

        @NotBlank(message = "Le nom du destinataire est obligatoire")
        @Size(max = 100, message = "Le nom du destinataire ne doit pas dépasser 100 caractères")
        String destinataireNom,

        @NotBlank(message = "L'adresse du destinataire est obligatoire")
        @Size(max = 255, message = "L'adresse ne doit pas dépasser 255 caractères")
        String adresseDestinataire,

        @NotNull(message = "Le poids est obligatoire")
        @Positive(message = "Le poids doit être strictement positif (en kg)")
        @DecimalMax(value = "1000.0", message = "Le poids ne doit pas dépasser 1000 kg")
        Double poids,

        @NotNull(message = "La tournée (routeId) est obligatoire")
        @Positive(message = "routeId doit être un identifiant positif")
        Long routeId
) {
}