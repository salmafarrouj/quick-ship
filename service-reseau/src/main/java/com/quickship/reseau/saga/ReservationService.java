package com.quickship.reseau.saga;

import com.quickship.contratevent.client.ColisClientValideEvent;
import com.quickship.contratevent.colis.ColisAnnuleEvent;
import com.quickship.contratevent.commun.ColisPayload;
import com.quickship.contratevent.commun.TopicsSaga;
import com.quickship.contratevent.reseau.ColisPlaceRefuseeEvent;
import com.quickship.contratevent.reseau.ColisPlaceReserveeEvent;
import com.quickship.reseau.entity.Reservation;
import com.quickship.reseau.entity.Route;
import com.quickship.reseau.entity.StatutReservation;
import com.quickship.reseau.inbox.Inbox;
import com.quickship.reseau.messaging.MessageSaga;
import com.quickship.reseau.repository.ReservationRepository;
import com.quickship.reseau.repository.RouteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * V8 : étape « place » de la saga (service-reseau possède la capacité des tournées).
 * V8.1 : garde d'inbox en premier dans chaque traitement ; publication via l'outbox.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ReservationService {

    private final RouteRepository routeRepository;
    private final ReservationRepository reservationRepository;
    private final ApplicationEventPublisher evenements;
    private final Inbox inbox;   // V8.1

    /**
     * colis.client.valide : réserve une place, dans UNE transaction
     * (place décomptée + ligne de réservation, contrainte unique sur le colis).
     * Vérifie : tournée existante, pas encore partie, adresse dans la ville d'arrivée, place disponible.
     */
    public void surClientValide(ColisClientValideEvent e) {
        if (!inbox.premiereFois(e.eventId())) {
            return;
        }
        ColisPayload colis = e.colis();
        String cle = String.valueOf(colis.id());

        // Rejeu (test T1) : la place de ce colis est déjà réservée, on ignore sans rien publier
        if (reservationRepository.existsByShipmentId(colis.id())) {
            log.info("[Saga] Rejeu ignoré : une réservation existe déjà pour le colis {}", colis.id());
            return;
        }

        Optional<Route> trouvee = routeRepository.findById(colis.routeId());
        if (trouvee.isEmpty()) {
            refuser(e, colis, "Tournée " + colis.routeId() + " introuvable");
            return;
        }
        Route route = trouvee.get();

        if (route.getDateDepart().isBefore(LocalDate.now())) {
            refuser(e, colis, "La tournée " + route.getId() + " est déjà partie (départ le " + route.getDateDepart() + ")");
            return;
        }
        if (!normaliser(colis.adresseDestinataire()).contains(normaliser(route.getVilleArrivee()))) {
            refuser(e, colis, "L'adresse du destinataire doit se trouver à " + route.getVilleArrivee()
                    + ", ville d'arrivée de la tournée " + route.getId());
            return;
        }
        if (routeRepository.reserverPlace(route.getId()) == 0) {
            refuser(e, colis, "Plus aucune place disponible sur la tournée " + route.getId()
                    + " (capacité : " + route.getCapaciteColis() + " colis)");
            return;
        }

        Reservation reservation = reservationRepository.saveAndFlush(Reservation.builder()
                .shipmentId(colis.id())
                .routeId(route.getId())
                .statut(StatutReservation.RESERVEE)
                .dateReservation(LocalDateTime.now())
                .build());

        ColisPayload enrichi = colis.avecTournee(route.getVilleDepart(), route.getVilleArrivee(),
                route.getDateDepart().toString());
        evenements.publishEvent(new MessageSaga(TopicsSaga.PLACE_RESERVEE, cle,
                ColisPlaceReserveeEvent.depuis(e, enrichi, reservation.getId())));
        log.info("[Saga] Colis {} : place réservée sur la tournée {} (réservation {}) → colis.place.reservee",
                colis.id(), route.getId(), reservation.getId());
    }

    /**
     * colis.annule : compensation. Si une place est réservée pour ce colis, elle est rendue.
     * Idempotent : un second colis.annule ne libère rien (UPDATE conditionnel RESERVEE → LIBEREE).
     */
    public void surColisAnnule(ColisAnnuleEvent e) {
        if (!inbox.premiereFois(e.eventId())) {
            return;
        }
        Long shipmentId = e.colis().id();
        if (reservationRepository.liberer(shipmentId) == 0) {
            log.info("[Saga] colis.annule pour le colis {} : aucune place réservée à libérer", shipmentId);
            return;
        }
        Reservation reservation = reservationRepository.findByShipmentId(shipmentId).orElseThrow();
        routeRepository.libererPlace(reservation.getRouteId());
        log.info("[Saga] Compensation : place du colis {} libérée sur la tournée {}", shipmentId, reservation.getRouteId());
    }

    // ------------------------------------------------------------------ utilitaires

    private void refuser(ColisClientValideEvent e, ColisPayload colis, String motif) {
        evenements.publishEvent(new MessageSaga(TopicsSaga.PLACE_REFUSEE, String.valueOf(colis.id()),
                ColisPlaceRefuseeEvent.depuis(e, colis, motif)));
        log.info("[Saga] Colis {} : place refusée ({}) → colis.place.refusee", colis.id(), motif);
    }

    /** Minuscules, sans accents : "Fès" et "fes" deviennent identiques. */
    private static String normaliser(String texte) {
        return Normalizer.normalize(texte, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .trim();
    }
}
