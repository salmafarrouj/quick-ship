package com.quickship.notification.messaging;

import com.quickship.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * V7 : consomme les événements métier publiés dans Kafka (remplace les @RabbitListener de la V5).
 * Les deux listeners font partie du même groupe : notification-service-group.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationListener {

    private final RedacteurMessages redacteur;
    private final NotificationService notificationService;

    /** Événements de colis : le JSON est converti en EvenementColis (notre copie locale du contrat). */
    @KafkaListener(topics = "${quickship.kafka.topic.colis}",
            properties = "spring.json.value.default.type=com.quickship.notification.messaging.EvenementColis")
    public void surEvenementColis(@Payload EvenementColis evenement,
                                  @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                                  @Header(KafkaHeaders.OFFSET) long offset) {
        log.info("[Kafka] Message reçu : {} colis={} partition={} offset={} eventId={} (contrat v{})",
                evenement.code(), evenement.numeroSuivi(), partition, offset,
                evenement.eventId(), evenement.eventVersion());

        notificationService.enregistrer(evenement.code(), evenement.customerId(),
                evenement.numeroSuivi(), redacteur.pour(evenement));
    }

    /** Événements de réclamation. */
    @KafkaListener(topics = "${quickship.kafka.topic.reclamations}",
            properties = "spring.json.value.default.type=com.quickship.notification.messaging.EvenementReclamation")
    public void surEvenementReclamation(@Payload EvenementReclamation evenement,
                                        @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                                        @Header(KafkaHeaders.OFFSET) long offset) {
        log.info("[Kafka] Message reçu : {} réclamation={} partition={} offset={} eventId={} (contrat v{})",
                evenement.code(), evenement.claimId(), partition, offset,
                evenement.eventId(), evenement.eventVersion());

        notificationService.enregistrer(evenement.code(), evenement.customerId(),
                "Réclamation " + evenement.claimId(), redacteur.pour(evenement));
    }
}