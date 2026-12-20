package com.quickship.expeditions.messaging;

import com.quickship.expeditions.entity.Shipment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * V7 : contrat d'événement de colis, version 1 (publié dans le topic quickship.colis.events).
 * service-notification possède sa propre copie de ce record, avec le même JSON.
 */
public record EvenementColis(
        /** Identifiant unique de l'événement, généré ici (sert à repérer les doublons). */
        UUID eventId,
        /** Version du contrat : 1. */
        int eventVersion,
        /** Date de l'événement en UTC, format ISO-8601 (ex : 2026-12-20T22:40:12.345Z). */
        String occurredAt,
        TypeEvenementColis type,
        Long shipmentId,
        String numeroSuivi,
        Long customerId,
        String statut,
        String destinataireNom,
        BigDecimal montantTransport,
        /** Motif d'un retour ou d'une perte, nom du réceptionnaire d'une livraison... */
        String detail
) {

    /** Version actuelle du contrat. */
    public static final int VERSION = 1;

    /** Fabrique l'événement à partir du colis. */
    public static EvenementColis de(Shipment colis, TypeEvenementColis type, String detail) {
        return new EvenementColis(
                UUID.randomUUID(),
                VERSION,
                Instant.now().toString(),
                type,
                colis.getId(),
                colis.getNumeroSuivi(),
                colis.getCustomerId(),
                colis.getStatut().name(),
                colis.getDestinataireNom(),
                colis.getMontantTransport(),
                detail
        );
    }

    /** Clé Kafka : tous les événements d'un même colis vont dans la même partition (ordre garanti). */
    public String cle() {
        return String.valueOf(shipmentId);
    }
}