package com.quickship.clients.saga;

import com.quickship.contratevent.colis.ColisCreeEvent;
import com.quickship.contratevent.commun.TopicsSaga;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * V8 : service-clients écoute colis.cree (groupe service-clients-saga).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ValidationClientListener {

    private final ValidationClientService validation;

    @KafkaListener(topics = TopicsSaga.COLIS_CREE,
            properties = "spring.json.value.default.type=com.quickship.contratevent.colis.ColisCreeEvent")
    public void surColisCree(ColisCreeEvent e) {
        log.info("[Saga] Reçu {} colis={} eventId={} correlationId={}", TopicsSaga.COLIS_CREE, e.colis().id(), e.eventId(), e.correlationId());
        validation.surColisCree(e);
    }
}
