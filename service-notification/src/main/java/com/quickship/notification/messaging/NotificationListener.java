package com.quickship.notification.messaging;

import com.quickship.notification.config.RabbitConfig;
import com.quickship.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Consomme les événements métier publiés dans RabbitMQ.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationListener {

    private final RedacteurMessages redacteur;
    private final NotificationService notificationService;

    @RabbitListener(queues = RabbitConfig.FILE_COLIS)
    public void surEvenementColis(@Payload EvenementColis evenement,
                                  @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String routingKey) {
        log.info("Reçu {} pour le colis {}", routingKey, evenement.numeroSuivi());
        notificationService.enregistrer(routingKey, evenement.customerId(),
                evenement.numeroSuivi(), redacteur.pour(evenement));
    }

    @RabbitListener(queues = RabbitConfig.FILE_RECLAMATIONS)
    public void surEvenementReclamation(@Payload EvenementReclamation evenement,
                                        @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String routingKey) {
        log.info("Reçu {} pour la réclamation {}", routingKey, evenement.claimId());
        notificationService.enregistrer(routingKey, evenement.customerId(),
                "Réclamation " + evenement.claimId(), redacteur.pour(evenement));
    }
}