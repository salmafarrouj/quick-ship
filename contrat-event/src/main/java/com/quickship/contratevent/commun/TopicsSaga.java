package com.quickship.contratevent.commun;

/**
 * V8 : les sept topics de la saga de création d'un colis.
 * Nom = colis.<ce qui est traité>.<fait au passé> : un nom dit ce qui s'est passé, jamais ce qu'il faut faire.
 * 3 partitions chacun, clé Kafka = id du colis (un colis = une partition = un ordre).
 */
public final class TopicsSaga {

    public static final String COLIS_CREE = "colis.cree";
    public static final String CLIENT_VALIDE = "colis.client.valide";
    public static final String CLIENT_REFUSE = "colis.client.refuse";
    public static final String PLACE_RESERVEE = "colis.place.reservee";
    public static final String PLACE_REFUSEE = "colis.place.refusee";
    public static final String COLIS_CONFIRME = "colis.confirme";
    public static final String COLIS_ANNULE = "colis.annule";

    private TopicsSaga() {
    }
}
