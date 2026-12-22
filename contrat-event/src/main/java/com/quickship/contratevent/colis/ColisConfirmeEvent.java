package com.quickship.contratevent.colis;

import com.quickship.contratevent.commun.ColisPayload;
import com.quickship.contratevent.commun.EnveloppeEvenement;

import java.util.UUID;

/** Topic colis.confirme : la place est réservée, le colis est CONFIRME. Publié par service-expeditions. */
public record ColisConfirmeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        ColisPayload colis) implements EnveloppeEvenement {

    /** Événement dérivé : reprend le correlationId de la source et met son eventId en causationId. */
    public static ColisConfirmeEvent depuis(EnveloppeEvenement source, ColisPayload colis) {
        return new ColisConfirmeEvent(EnveloppeEvenement.occurrence(), VERSION, EnveloppeEvenement.maintenant(),
                source.correlationId(), source.eventId(), colis);
    }
}
