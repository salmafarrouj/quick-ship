package com.quickship.expeditions.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publie les événements de colis dans RabbitMQ, uniquement après la validation de la transaction.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EvenementColisPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final TopicExchange quickshipExchange;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void publier(EvenementColis evenement) {
        try {
            rabbitTemplate.convertAndSend(quickshipExchange.getName(),
                    evenement.type().getRoutingKey(), evenement);
            log.info("Événement publié : {} pour le colis {}",
                    evenement.type().getRoutingKey(), evenement.numeroSuivi());
        } catch (AmqpException e) {
            // RabbitMQ indisponible : le métier n'est pas bloqué, on journalise seulement
            log.warn("Événement {} non publié pour le colis {} : {}",
                    evenement.type().getRoutingKey(), evenement.numeroSuivi(), e.getMessage());
        }
    }
}