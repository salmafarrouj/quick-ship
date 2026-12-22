package com.quickship.contratevent.colis;

import com.quickship.contratevent.commun.ColisPayload;
import com.quickship.contratevent.commun.EnveloppeEvenement;

import java.util.UUID;

/** Topic colis.annule : le colis est ANNULE (avec le motif). Publié par service-expeditions. */
public record ColisAnnuleEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        ColisPayload colis, String motif) implements EnveloppeEvenement {

    /** Événement dérivé : reprend le correlationId de la source et met son eventId en causationId. */
    public static ColisAnnuleEvent depuis(EnveloppeEvenement source, ColisPayload colis, String motif) {
        return new ColisAnnuleEvent(EnveloppeEvenement.occurrence(), VERSION, EnveloppeEvenement.maintenant(),
                source.correlationId(), source.eventId(), colis, motif);
    }
}
