package com.quickship.contratevent.client;

import com.quickship.contratevent.commun.ColisPayload;
import com.quickship.contratevent.commun.EnveloppeEvenement;

import java.util.UUID;

/** Topic colis.client.valide : compte ACTIF et crédit suffisant (payload enrichi de l'e-mail). Publié par service-clients. */
public record ColisClientValideEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        ColisPayload colis) implements EnveloppeEvenement {

    /** Événement dérivé : reprend le correlationId de la source et met son eventId en causationId. */
    public static ColisClientValideEvent depuis(EnveloppeEvenement source, ColisPayload colis) {
        return new ColisClientValideEvent(EnveloppeEvenement.occurrence(), VERSION, EnveloppeEvenement.maintenant(),
                source.correlationId(), source.eventId(), colis);
    }
}
