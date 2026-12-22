package com.quickship.reseau.saga;

import com.quickship.contratevent.client.ColisClientValideEvent;
import com.quickship.contratevent.colis.ColisAnnuleEvent;
import com.quickship.contratevent.commun.TopicsSaga;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * V8 : service-reseau écoute colis.client.valide (réserver) et colis.annule (compenser).
 * Groupe : service-reseau-saga.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationListener {

    private final ReservationService reservation;

    @KafkaListener(topics = TopicsSaga.CLIENT_VALIDE,
            properties = "spring.json.value.default.type=com.quickship.contratevent.client.ColisClientValideEvent")
    public void surClientValide(ColisClientValideEvent e) {
        log.info("[Saga] Reçu {} colis={} eventId={} correlationId={}", TopicsSaga.CLIENT_VALIDE, e.colis().id(), e.eventId(), e.correlationId());
        reservation.surClientValide(e);
    }

    @KafkaListener(topics = TopicsSaga.COLIS_ANNULE,
            properties = "spring.json.value.default.type=com.quickship.contratevent.colis.ColisAnnuleEvent")
    public void surColisAnnule(ColisAnnuleEvent e) {
        log.info("[Saga] Reçu {} colis={} eventId={} motif={}", TopicsSaga.COLIS_ANNULE, e.colis().id(), e.eventId(), e.motif());
        reservation.surColisAnnule(e);
    }
}
