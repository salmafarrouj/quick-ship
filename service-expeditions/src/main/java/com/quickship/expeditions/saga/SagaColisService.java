package com.quickship.expeditions.saga;

import com.quickship.contratevent.client.ColisClientRefuseEvent;
import com.quickship.contratevent.client.ColisClientValideEvent;
import com.quickship.contratevent.colis.ColisAnnuleEvent;
import com.quickship.contratevent.colis.ColisConfirmeEvent;
import com.quickship.contratevent.commun.ColisPayload;
import com.quickship.contratevent.commun.EnveloppeEvenement;
import com.quickship.contratevent.commun.TopicsSaga;
import com.quickship.contratevent.reseau.ColisPlaceRefuseeEvent;
import com.quickship.contratevent.reseau.ColisPlaceReserveeEvent;
import com.quickship.expeditions.entity.Shipment;
import com.quickship.expeditions.entity.StatutColis;
import com.quickship.expeditions.entity.TrackingEntry;
import com.quickship.expeditions.inbox.Inbox;
import com.quickship.expeditions.messaging.MessageSaga;
import com.quickship.expeditions.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * V8 : réactions de service-expeditions aux faits publiés par les autres services.
 * Chaque transition est un UPDATE conditionnel : 0 ligne modifiée = message rejoué ou en retard, ignoré.
 * V8.1 : chaque traitement commence par la garde d'inbox (même transaction que l'effet).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SagaColisService {

    /** Les statuts « saga en cours ». */
    private static final List<StatutColis> EN_COURS =
            List.of(StatutColis.EN_ATTENTE_CLIENT, StatutColis.EN_ATTENTE_PLACE);

    private final ShipmentRepository shipmentRepository;
    private final ApplicationEventPublisher evenements;
    private final Inbox inbox;   // V8.1

    /** colis.client.valide : EN_ATTENTE_CLIENT → EN_ATTENTE_PLACE (rien à publier : reseau écoute le même fait). */
    public void surClientValide(ColisClientValideEvent e) {
        if (!inbox.premiereFois(e.eventId())) {
            return;
        }
        Long id = e.colis().id();
        if (shipmentRepository.transition(id, StatutColis.EN_ATTENTE_PLACE, List.of(StatutColis.EN_ATTENTE_CLIENT)) == 0) {
            log.info("[Saga] colis.client.valide ignoré pour le colis {} (déjà traité ou plus EN_ATTENTE_CLIENT)", id);
            return;
        }
        ajouterJalon(id, "Quick-Ship", "Compte expéditeur validé : réservation d'une place en cours");
        log.info("[Saga] Colis {} : EN_ATTENTE_CLIENT → EN_ATTENTE_PLACE", id);
    }

    /** colis.client.refuse : → ANNULE, puis colis.annule. */
    public void surClientRefuse(ColisClientRefuseEvent e) {
        if (!inbox.premiereFois(e.eventId())) {
            return;
        }
        annuler(e, e.colis(), e.motif());
    }

    /** colis.place.refusee : → ANNULE, puis colis.annule. */
    public void surPlaceRefusee(ColisPlaceRefuseeEvent e) {
        if (!inbox.premiereFois(e.eventId())) {
            return;
        }
        annuler(e, e.colis(), e.motif());
    }

    /**
     * colis.place.reservee : EN_ATTENTE_CLIENT ou EN_ATTENTE_PLACE → CONFIRME, puis colis.confirme.
     * (EN_ATTENTE_CLIENT est accepté : la réservation peut arriver avant que client.valide soit traité ici.)
     * Si le colis est déjà ANNULE, la place réservée doit être rendue : on republie colis.annule (compensation).
     */
    public void surPlaceReservee(ColisPlaceReserveeEvent e) {
        if (!inbox.premiereFois(e.eventId())) {
            return;
        }
        Long id = e.colis().id();
        if (shipmentRepository.transition(id, StatutColis.CONFIRME, EN_COURS) == 1) {
            ColisPayload colis = e.colis();
            ajouterJalon(id, "Dépôt de " + colis.villeDepart(), "Place réservée sur la tournée "
                    + colis.villeDepart() + " → " + colis.villeArrivee() + " du " + colis.dateDepart() + " : colis confirmé");
            publier(TopicsSaga.COLIS_CONFIRME, id, ColisConfirmeEvent.depuis(e, colis.avecStatut(StatutColis.CONFIRME.name())));
            log.info("[Saga] Colis {} : → CONFIRME (réservation {})", id, e.reservationId());
            return;
        }

        Optional<Shipment> colis = shipmentRepository.findById(id);
        if (colis.isPresent() && colis.get().getStatut() == StatutColis.ANNULE) {
            log.warn("[Saga] Place réservée pour le colis {} déjà ANNULE : colis.annule republié pour libérer la place", id);
            publier(TopicsSaga.COLIS_ANNULE, id, ColisAnnuleEvent.depuis(e,
                    e.colis().avecStatut(StatutColis.ANNULE.name()), "Colis déjà annulé : place à libérer"));
        } else {
            log.info("[Saga] colis.place.reservee ignoré pour le colis {} (déjà traité)", id);
        }
    }

    // ------------------------------------------------------------------ utilitaires

    private void annuler(EnveloppeEvenement source, ColisPayload colis, String motif) {
        Long id = colis.id();
        if (shipmentRepository.transition(id, StatutColis.ANNULE, EN_COURS) == 0) {
            log.info("[Saga] Refus ignoré pour le colis {} (déjà traité ou saga terminée)", id);
            return;
        }
        ajouterJalon(id, "Quick-Ship", "Colis annulé : " + motif);
        publier(TopicsSaga.COLIS_ANNULE, id, ColisAnnuleEvent.depuis(source, colis.avecStatut(StatutColis.ANNULE.name()), motif));
        log.info("[Saga] Colis {} : → ANNULE ({})", id, motif);
    }

    private void ajouterJalon(Long id, String localisation, String commentaire) {
        shipmentRepository.findById(id).ifPresent(colis -> {
            colis.ajouterJalon(TrackingEntry.builder()
                    .date(LocalDateTime.now())
                    .localisation(localisation)
                    .commentaire(commentaire)
                    .build());
            shipmentRepository.save(colis);
        });
    }

    private void publier(String topic, Long id, Object evenement) {
        evenements.publishEvent(new MessageSaga(topic, String.valueOf(id), evenement));
    }
}
