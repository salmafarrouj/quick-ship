package com.quickship.expeditions.entity;

/**
 * Cycle de vie d'un colis.
 * V8 (saga) : EN_ATTENTE_CLIENT → EN_ATTENTE_PLACE → CONFIRME, ou ANNULE à tout moment de la saga.
 * Puis, comme avant : CONFIRME → EN_TRANSIT → LIVRE / RETOUR / PERDU.
 */
public enum StatutColis {

    /** V8 : demande enregistrée, service-clients vérifie le compte et le crédit. */
    EN_ATTENTE_CLIENT,

    /** V8 : compte validé, service-reseau réserve une place sur la tournée. */
    EN_ATTENTE_PLACE,

    /** V8 : place réservée, le colis est accepté (remplace l'ancien EN_ATTENTE). */
    CONFIRME,

    /** V8 : demande refusée (compte ou tournée) ou annulée (statut final). */
    ANNULE,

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
        return this == LIVRE || this == RETOUR || this == PERDU || this == ANNULE;
    }

    /**
     * Les transitions du cycle de vie déclenchées par l'API (départ, livraison...).
     * Les transitions de la saga se font par UPDATE conditionnel (ShipmentRepository.transition).
     */
    public boolean peutPasserA(StatutColis cible) {
        return switch (this) {
            case CONFIRME -> cible == EN_TRANSIT;
            case EN_TRANSIT -> cible == LIVRE || cible == RETOUR || cible == PERDU;
            default -> false;
        };
    }
}
