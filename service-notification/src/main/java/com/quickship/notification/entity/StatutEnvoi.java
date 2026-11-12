package com.quickship.notification.entity;

/**
 * État de l'envoi de l'email d'une notification.
 */
public enum StatutEnvoi {
    /** Enregistrée, email pas encore envoyé (étape 4) */
    NON_ENVOYEE,
    /** Email envoyé avec succès (étape 5) */
    ENVOYEE,
    /** L'envoi de l'email a échoué */
    ECHEC
}