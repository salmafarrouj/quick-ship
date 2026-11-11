package com.quickship.clients.messaging;

import com.quickship.clients.entity.Claim;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Message publié dans RabbitMQ quand une réclamation est ouverte ou décidée.
 */
public record EvenementReclamation(
        TypeEvenementReclamation type,
        Long claimId,
        Long shipmentId,
        Long customerId,
        BigDecimal montant,
        String statut,
        String description,
        LocalDateTime date
) {

    /** Fabrique l'événement à partir de la réclamation. */
    public static EvenementReclamation de(Claim claim, TypeEvenementReclamation type) {
        return new EvenementReclamation(
                type,
                claim.getId(),
                claim.getShipmentId(),
                claim.getCustomer().getId(),
                claim.getMontant(),
                claim.getStatut().name(),
                claim.getDescription(),
                LocalDateTime.now()
        );
    }
}