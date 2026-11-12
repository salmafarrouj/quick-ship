package com.quickship.notification.messaging;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Événement de colis reçu de RabbitMQ (même JSON que celui publié par service-expeditions).
 * Copie locale : les services ne partagent pas de classes.
 */
public record EvenementColis(
        String type,
        Long shipmentId,
        String numeroSuivi,
        Long customerId,
        String statut,
        String destinataireNom,
        BigDecimal montantTransport,
        String detail,
        LocalDateTime date
) {
}