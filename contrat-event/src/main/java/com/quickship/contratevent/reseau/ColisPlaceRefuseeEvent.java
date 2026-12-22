package com.quickship.contratevent.reseau;

import com.quickship.contratevent.commun.ColisPayload;
import com.quickship.contratevent.commun.EnveloppeEvenement;

import java.util.UUID;

/** Topic colis.place.refusee : tournée inconnue, partie, pleine ou destination hors ville d'arrivée. Publié par service-reseau. */
public record ColisPlaceRefuseeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        ColisPayload colis, String motif) implements EnveloppeEvenement {

    /** Événement dérivé : reprend le correlationId de la source et met son eventId en causationId. */
    public static ColisPlaceRefuseeEvent depuis(EnveloppeEvenement source, ColisPayload colis, String motif) {
        return new ColisPlaceRefuseeEvent(EnveloppeEvenement.occurrence(), VERSION, EnveloppeEvenement.maintenant(),
                source.correlationId(), source.eventId(), colis, motif);
    }
}
