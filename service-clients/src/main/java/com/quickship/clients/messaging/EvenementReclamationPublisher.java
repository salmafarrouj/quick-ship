package com.quickship.clients.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publie les événements de réclamation dans RabbitMQ, après la validation de la transaction.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EvenementReclamationPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final TopicExchange quickshipExchange;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void publier(EvenementReclamation evenement) {
        try {
            rabbitTemplate.convertAndSend(quickshipExchange.getName(),
                    evenement.type().getRoutingKey(), evenement);
            log.info("Événement publié : {} pour la réclamation {}",
                    evenement.type().getRoutingKey(), evenement.claimId());
        } catch (AmqpException e) {
            log.warn("Événement {} non publié pour la réclamation {} : {}",
                    evenement.type().getRoutingKey(), evenement.claimId(), e.getMessage());
        }
    }
}