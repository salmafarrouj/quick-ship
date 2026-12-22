package com.quickship.contratevent.client;

import com.quickship.contratevent.commun.ColisPayload;
import com.quickship.contratevent.commun.EnveloppeEvenement;

import java.util.UUID;

/** Topic colis.client.refuse : compte inconnu, suspendu ou crédit insuffisant. Publié par service-clients. */
public record ColisClientRefuseEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        ColisPayload colis, String motif) implements EnveloppeEvenement {

    /** Événement dérivé : reprend le correlationId de la source et met son eventId en causationId. */
    public static ColisClientRefuseEvent depuis(EnveloppeEvenement source, ColisPayload colis, String motif) {
        return new ColisClientRefuseEvent(EnveloppeEvenement.occurrence(), VERSION, EnveloppeEvenement.maintenant(),
                source.correlationId(), source.eventId(), colis, motif);
    }
}
