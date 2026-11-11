package com.quickship.clients.entity;

/**
 * Statut d'une réclamation : OUVERTE → ACCEPTEE ou REJETEE.
 */
public enum StatutClaim {
    /** Réclamation enregistrée, en attente de décision. */
    OUVERTE,
    /** Réclamation acceptée : le client sera indemnisé (statut final). */
    ACCEPTEE,
    /** Réclamation rejetée (statut final). */
    REJETEE
}