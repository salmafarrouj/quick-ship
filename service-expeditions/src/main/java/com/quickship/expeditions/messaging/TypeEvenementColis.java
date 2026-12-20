package com.quickship.expeditions.messaging;

/**
 * Les types d'événements de colis publiés dans Kafka (topic quickship.colis.events).
 */
public enum TypeEvenementColis {

    CREE("colis.cree"),
    DEPART("colis.depart"),
    LIVRE("colis.livre"),
    RETOUR("colis.retour"),
    PERTE("colis.perte");

    /** Code lisible de l'événement (utilisé dans les logs et l'historique des notifications). */
    private final String code;

    TypeEvenementColis(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}