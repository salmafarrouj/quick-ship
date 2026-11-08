package com.quickship.clients.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Un montant envoyé à l'API (vérification de crédit, encours, règlement).
 */
public record MontantRequest(

        @NotNull(message = "Le montant est obligatoire")
        @DecimalMin(value = "0.01", message = "Le montant doit être strictement positif")
        @Digits(integer = 10, fraction = 2, message = "Le montant doit avoir au plus 2 décimales")
        BigDecimal montant
) {
}