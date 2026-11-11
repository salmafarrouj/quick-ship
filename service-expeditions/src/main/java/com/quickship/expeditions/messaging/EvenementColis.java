package com.quickship.expeditions.messaging;

import com.quickship.expeditions.entity.Shipment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Message publié dans RabbitMQ quand un colis change d'état.
 * Il contient tout ce qu'il faut pour prévenir le client, sans rappeler service-expeditions.
 */
public record EvenementColis(
        TypeEvenementColis type,
        Long shipmentId,
        String numeroSuivi,
        Long customerId,
        String statut,
        String destinataireNom,
        BigDecimal montantTransport,
        /** Motif d'un retour ou d'une perte, nom du réceptionnaire d'une livraison... */
        String detail,
        LocalDateTime date
) {

    /** Fabrique l'événement à partir du colis. */
    public static EvenementColis de(Shipment colis, TypeEvenementColis type, String detail) {
        return new EvenementColis(
                type,
                colis.getId(),
                colis.getNumeroSuivi(),
                colis.getCustomerId(),
                colis.getStatut().name(),
                colis.getDestinataireNom(),
                colis.getMontantTransport(),
                detail,
                LocalDateTime.now()
        );
    }
}