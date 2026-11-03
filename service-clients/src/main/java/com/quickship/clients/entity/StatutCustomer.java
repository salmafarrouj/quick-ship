package com.quickship.clients.entity;

/**
 * Statut d'un compte expéditeur.
 */
public enum StatutCustomer {
    /** Le compte peut expédier des colis. */
    ACTIF,
    /** Le compte est bloqué : aucune nouvelle expédition acceptée. */
    SUSPENDU
}