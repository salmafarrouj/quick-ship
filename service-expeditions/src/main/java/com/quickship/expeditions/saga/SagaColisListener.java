package com.quickship.expeditions.saga;

import com.quickship.contratevent.client.ColisClientRefuseEvent;
import com.quickship.contratevent.client.ColisClientValideEvent;
import com.quickship.contratevent.commun.TopicsSaga;
import com.quickship.contratevent.reseau.ColisPlaceRefuseeEvent;
import com.quickship.contratevent.reseau.ColisPlaceReserveeEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * V8 : service-expeditions écoute les quatre faits qui font avancer ses colis.
 * Groupe : service-expeditions-saga (voir config-repo/service-expeditions.properties).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SagaColisListener {

    private final SagaColisService saga;

    @KafkaListener(topics = TopicsSaga.CLIENT_VALIDE,
            properties = "spring.json.value.default.type=com.quickship.contratevent.client.ColisClientValideEvent")
    public void surClientValide(ColisClientValideEvent e) {
        log.info("[Saga] Reçu {} colis={} eventId={} correlationId={}", TopicsSaga.CLIENT_VALIDE, e.colis().id(), e.eventId(), e.correlationId());
        saga.surClientValide(e);
    }

    @KafkaListener(topics = TopicsSaga.CLIENT_REFUSE,
            properties = "spring.json.value.default.type=com.quickship.contratevent.client.ColisClientRefuseEvent")
    public void surClientRefuse(ColisClientRefuseEvent e) {
        log.info("[Saga] Reçu {} colis={} eventId={} motif={}", TopicsSaga.CLIENT_REFUSE, e.colis().id(), e.eventId(), e.motif());
        saga.surClientRefuse(e);
    }

    @KafkaListener(topics = TopicsSaga.PLACE_RESERVEE,
            properties = "spring.json.value.default.type=com.quickship.contratevent.reseau.ColisPlaceReserveeEvent")
    public void surPlaceReservee(ColisPlaceReserveeEvent e) {
        log.info("[Saga] Reçu {} colis={} eventId={} reservation={}", TopicsSaga.PLACE_RESERVEE, e.colis().id(), e.eventId(), e.reservationId());
        saga.surPlaceReservee(e);
    }

    @KafkaListener(topics = TopicsSaga.PLACE_REFUSEE,
            properties = "spring.json.value.default.type=com.quickship.contratevent.reseau.ColisPlaceRefuseeEvent")
    public void surPlaceRefusee(ColisPlaceRefuseeEvent e) {
        log.info("[Saga] Reçu {} colis={} eventId={} motif={}", TopicsSaga.PLACE_REFUSEE, e.colis().id(), e.eventId(), e.motif());
        saga.surPlaceRefusee(e);
    }
}
