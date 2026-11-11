package com.quickship.expeditions.event;

import com.quickship.expeditions.client.ClaimClient;
import com.quickship.expeditions.client.ClaimDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Ouvre automatiquement une réclamation dans service-clients
 * quand un colis est retourné ou perdu.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReclamationAutomatiqueListener {

    private final ClaimClient claimClient;

    /**
     * Exécuté APRÈS le commit de la transaction : le nouveau statut (RETOUR / PERDU)
     * est alors visible par service-clients quand il vient vérifier le colis.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void ouvrirReclamation(ColisIncidentEvent event) {
        try {
            ClaimDto claim = claimClient.ouvrir(
                    new ClaimClient.NouvelleReclamationDto(event.shipmentId(), event.description()));
            log.info("Réclamation {} ouverte automatiquement pour le colis {}", claim.id(), event.numeroSuivi());
        } catch (RuntimeException e) {
            // Le changement de statut est déjà validé : on ne l'annule pas.
            // La réclamation pourra être ouverte manuellement (POST /api/claims).
            log.error("Réclamation automatique non ouverte pour le colis {} : à ouvrir manuellement",
                    event.numeroSuivi(), e);
        }
    }
}