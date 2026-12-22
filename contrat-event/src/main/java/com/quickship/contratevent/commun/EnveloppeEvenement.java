package com.quickship.contratevent.commun;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * V8 : les cinq champs imposés, présents en tête de chaque événement de la saga.
 * Java pur : aucune dépendance à Spring, à JPA ou à une entité.
 */
public interface EnveloppeEvenement {

    /** Version actuelle du contrat. */
    int VERSION = 1;

    /** Identifiant unique de CETTE occurrence (sert à détecter un rejeu). */
    UUID eventId();

    /** Version du contrat : 1. */
    int eventVersion();

    /** Date de l'événement en UTC, format ISO-8601 (ex : 2026-12-22T10:21:33Z). */
    String occurredAt();

    /** Le processus : la clé d'idempotence du colis, constante d'un fait à l'autre. */
    String correlationId();

    /** eventId du message qui a déclenché celui-ci (null pour le premier). */
    UUID causationId();

    /** Nouvel identifiant d'occurrence. */
    static UUID occurrence() {
        return UUID.randomUUID();
    }

    /** Maintenant, en UTC, au format ISO-8601 (à la seconde). */
    static String maintenant() {
        return Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
    }
}
