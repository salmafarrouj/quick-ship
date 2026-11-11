package com.quickship.expeditions.messaging;

/**
 * Les événements de colis publiés dans RabbitMQ, avec leur routing key.
 */
public enum TypeEvenementColis {

    CREE("colis.cree"),
    DEPART("colis.depart"),
    LIVRE("colis.livre"),
    RETOUR("colis.retour"),
    PERTE("colis.perte");

    private final String routingKey;

    TypeEvenementColis(String routingKey) {
        this.routingKey = routingKey;
    }

    public String getRoutingKey() {
        return routingKey;
    }
}