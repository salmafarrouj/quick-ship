package com.quickship.clients.messaging;

/**
 * Les types d'événements de réclamation publiés dans Kafka (topic quickship.reclamations.events).
 */
public enum TypeEvenementReclamation {

    OUVERTE("reclamation.ouverte"),
    ACCEPTEE("reclamation.acceptee"),
    REJETEE("reclamation.rejetee");

    /** Code lisible de l'événement (utilisé dans les logs et l'historique des notifications). */
    private final String code;

    TypeEvenementReclamation(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}