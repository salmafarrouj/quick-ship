package com.quickship.notification.messaging;

import com.quickship.contratevent.colis.ColisAnnuleEvent;
import com.quickship.contratevent.colis.ColisConfirmeEvent;
import com.quickship.contratevent.commun.TopicsSaga;
import com.quickship.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * V8 : e-mails de fin de saga. Même groupe que la V7 (notification-service-group).
 * L'e-mail du client voyage dans l'événement : pas d'appel à service-clients pour colis.confirme.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SagaNotificationListener {

    private final RedacteurMessages redacteur;
    private final NotificationService notificationService;

    @KafkaListener(topics = TopicsSaga.COLIS_CONFIRME,
            properties = "spring.json.value.default.type=com.quickship.contratevent.colis.ColisConfirmeEvent")
    public void surColisConfirme(ColisConfirmeEvent e) {
        log.info("[Saga] Reçu {} colis={} eventId={} correlationId={}", TopicsSaga.COLIS_CONFIRME,
                e.colis().numeroSuivi(), e.eventId(), e.correlationId());
        notificationService.enregistrerSaga(e.eventId(), TopicsSaga.COLIS_CONFIRME, e.colis().customerId(),
                e.colis().numeroSuivi(), e.colis().emailClient(), redacteur.pour(e));
    }

    @KafkaListener(topics = TopicsSaga.COLIS_ANNULE,
            properties = "spring.json.value.default.type=com.quickship.contratevent.colis.ColisAnnuleEvent")
    public void surColisAnnule(ColisAnnuleEvent e) {
        log.info("[Saga] Reçu {} colis={} eventId={} motif={}", TopicsSaga.COLIS_ANNULE,
                e.colis().numeroSuivi(), e.eventId(), e.motif());
        notificationService.enregistrerSaga(e.eventId(), TopicsSaga.COLIS_ANNULE, e.colis().customerId(),
                e.colis().numeroSuivi(), e.colis().emailClient(), redacteur.pour(e));
    }
}
