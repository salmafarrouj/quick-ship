package com.quickship.notification.messaging;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * V7 : contrat d'événement de réclamation, version 1, reçu du topic quickship.reclamations.events.
 * Copie locale : même JSON que le record publié par service-clients.
 */
public record EvenementReclamation(
        UUID eventId,
        int eventVersion,
        String occurredAt,
        /** OUVERTE, ACCEPTEE ou REJETEE (reçu en texte). */
        String type,
        Long claimId,
        Long shipmentId,
        Long customerId,
        BigDecimal montant,
        String statut,
        String description
) {

    /** Code de l'événement pour l'historique : reclamation.ouverte... */
    public String code() {
        return "reclamation." + type.toLowerCase();
    }
}