package com.quickship.expeditions.client;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Réclamation telle que renvoyée par service-clients.
 */
public record ClaimDto(
        Long id,
        Long customerId,
        Long shipmentId,
        String description,
        BigDecimal montant,
        String statut,
        LocalDateTime dateOuverture
) {
}