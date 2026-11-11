package com.quickship.expeditions.event;

import com.quickship.expeditions.entity.StatutColis;

/**
 * Événement publié quand un colis passe au statut RETOUR ou PERDU.
 */
public record ColisIncidentEvent(
        Long shipmentId,
        String numeroSuivi,
        StatutColis statut,
        String motif
) {

    /** Texte de la réclamation ouverte automatiquement. */
    public String description() {
        return "Réclamation automatique : colis " + numeroSuivi + " " + statut + " (" + motif + ")";
    }
}