package com.quickship.expeditions.entity;

/**
 * Cycle de vie d'un colis :
 * EN_ATTENTE → EN_TRANSIT → LIVRE / RETOUR / PERDU
 */
public enum StatutColis {

    /** Colis accepté, place réservée sur la tournée, pas encore parti. */
    EN_ATTENTE,

    /** La tournée est partie avec le colis. */
    EN_TRANSIT,

    /** Colis livré au destinataire (statut final). */
    LIVRE,

    /** Colis retourné à l'expéditeur (statut final, déclenche une réclamation). */
    RETOUR,

    /** Colis perdu (statut final, déclenche une réclamation). */
    PERDU;

    /** Un statut final ne peut plus changer. */
    public boolean estFinal() {
        return this == LIVRE || this == RETOUR || this == PERDU;
    }
}