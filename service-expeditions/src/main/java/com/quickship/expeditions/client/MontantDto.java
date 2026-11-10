package com.quickship.expeditions.client;

import java.math.BigDecimal;

/**
 * Montant envoyé à service-clients (vérification de crédit, encours).
 */
public record MontantDto(BigDecimal montant) {
}