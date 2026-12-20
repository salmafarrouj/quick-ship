package com.quickship.clients.messaging;

import com.quickship.clients.entity.Claim;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * V7 : contrat d'événement de réclamation, version 1 (publié dans le topic quickship.reclamations.events).
 * service-notification possède sa propre copie de ce record, avec le même JSON.
 */
public record EvenementReclamation(
        /** Identifiant unique de l'événement, généré ici (sert à repérer les doublons). */
        UUID eventId,
        /** Version du contrat : 1. */
        int eventVersion,
        /** Date de l'événement en UTC, format ISO-8601. */
        String occurredAt,
        TypeEvenementReclamation type,
        Long claimId,
        Long shipmentId,
        Long customerId,
        BigDecimal montant,
        String statut,
        String description
) {

    /** Version actuelle du contrat. */
    public static final int VERSION = 1;

    /** Fabrique l'événement à partir de la réclamation. */
    public static EvenementReclamation de(Claim claim, TypeEvenementReclamation type) {
        return new EvenementReclamation(
                UUID.randomUUID(),
                VERSION,
                Instant.now().toString(),
                type,
                claim.getId(),
                claim.getShipmentId(),
                claim.getCustomer().getId(),
                claim.getMontant(),
                claim.getStatut().name(),
                claim.getDescription()
        );
    }

    /** Clé Kafka : tous les événements d'une même réclamation vont dans la même partition. */
    public String cle() {
        return String.valueOf(claimId);
    }
}