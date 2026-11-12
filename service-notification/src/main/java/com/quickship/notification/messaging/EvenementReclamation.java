package com.quickship.notification.messaging;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Événement de réclamation reçu de RabbitMQ (publié par service-clients).
 */
public record EvenementReclamation(
        String type,
        Long claimId,
        Long shipmentId,
        Long customerId,
        BigDecimal montant,
        String statut,
        String description,
        LocalDateTime date
) {
}