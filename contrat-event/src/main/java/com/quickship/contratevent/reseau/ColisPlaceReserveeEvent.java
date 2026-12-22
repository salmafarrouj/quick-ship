package com.quickship.contratevent.reseau;

import com.quickship.contratevent.commun.ColisPayload;
import com.quickship.contratevent.commun.EnveloppeEvenement;

import java.util.UUID;

/** Topic colis.place.reservee : une place est réservée sur la tournée (payload enrichi de la tournée). Publié par service-reseau. */
public record ColisPlaceReserveeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        ColisPayload colis, Long reservationId) implements EnveloppeEvenement {

    /** Événement dérivé : reprend le correlationId de la source et met son eventId en causationId. */
    public static ColisPlaceReserveeEvent depuis(EnveloppeEvenement source, ColisPayload colis, Long reservationId) {
        return new ColisPlaceReserveeEvent(EnveloppeEvenement.occurrence(), VERSION, EnveloppeEvenement.maintenant(),
                source.correlationId(), source.eventId(), colis, reservationId);
    }
}
