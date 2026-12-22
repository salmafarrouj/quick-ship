package com.quickship.contratevent.colis;

import com.quickship.contratevent.commun.ColisPayload;
import com.quickship.contratevent.commun.EnveloppeEvenement;

import java.util.UUID;

/** Topic colis.cree : un colis vient d'être enregistré (EN_ATTENTE_CLIENT). Publié par service-expeditions. */
public record ColisCreeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        ColisPayload colis) implements EnveloppeEvenement {

    /** Événement racine : nouvel identifiant, pas de cause ; correlationId = clé d'idempotence du colis. */
    public static ColisCreeEvent racine(String correlationId, ColisPayload colis) {
        return new ColisCreeEvent(EnveloppeEvenement.occurrence(), VERSION, EnveloppeEvenement.maintenant(),
                correlationId, null, colis);
    }
}
