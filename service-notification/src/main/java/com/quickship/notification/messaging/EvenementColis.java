package com.quickship.notification.messaging;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * V7 : contrat d'événement de colis, version 1, reçu du topic quickship.colis.events.
 * Copie locale : même JSON que le record publié par service-expeditions (les services ne partagent pas de classes).
 */
public record EvenementColis(
        UUID eventId,
        int eventVersion,
        String occurredAt,
        /** CREE, DEPART, LIVRE, RETOUR ou PERTE (reçu en texte). */
        String type,
        Long shipmentId,
        String numeroSuivi,
        Long customerId,
        String statut,
        String destinataireNom,
        BigDecimal montantTransport,
        String detail
) {

    /** Code de l'événement pour l'historique : colis.cree, colis.livre... */
    public String code() {
        return "colis." + type.toLowerCase();
    }
}