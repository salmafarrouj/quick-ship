package com.quickship.clients.messaging;

/**
 * Les événements de réclamation publiés dans RabbitMQ, avec leur routing key.
 */
public enum TypeEvenementReclamation {

    OUVERTE("reclamation.ouverte"),
    ACCEPTEE("reclamation.acceptee"),
    REJETEE("reclamation.rejetee");

    private final String routingKey;

    TypeEvenementReclamation(String routingKey) {
        this.routingKey = routingKey;
    }

    public String getRoutingKey() {
        return routingKey;
    }
}