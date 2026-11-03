package com.quickship.clients.dto;

import com.quickship.clients.entity.StatutCustomer;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Données envoyées par le client pour créer ou modifier un compte expéditeur.
 * L'encours n'en fait PAS partie : il est calculé par le serveur.
 */
public record CustomerRequest(

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
        String nom,

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "L'email n'est pas valide")
        @Size(max = 150, message = "L'email ne doit pas dépasser 150 caractères")
        String email,

        @NotNull(message = "Le plafond de crédit est obligatoire")
        @DecimalMin(value = "0.00", message = "Le plafond de crédit ne peut pas être négatif")
        @Digits(integer = 10, fraction = 2, message = "Le plafond de crédit doit avoir au plus 2 décimales")
        BigDecimal plafondCredit,

        /** Optionnel : ACTIF par défaut à la création, inchangé si absent en modification. */
        StatutCustomer statut
) {
}