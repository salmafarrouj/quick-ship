package com.quickship.expeditions.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * V8 : publie les événements de la saga dans Kafka, uniquement APRÈS le commit de la transaction locale.
 * Limite assumée en V8.0 (test T4) : si Kafka est injoignable à cet instant, l'événement est perdu
 * et le colis reste bloqué dans son statut d'attente. L'outbox de la V8.1 corrige cette limite.
 */
@Slf4j
@Component
public class PublicateurSaga {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public PublicateurSaga(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void publier(MessageSaga message) {
        try {
            kafkaTemplate.send(message.topic(), message.cle(), message.evenement())
                    .whenComplete((resultat, erreur) -> {
                        if (erreur != null) {
                            log.error("[Saga] Échec de publication sur {} (colis {}) : {}",
                                    message.topic(), message.cle(), erreur.getMessage());
                        } else {
                            log.info("[Saga] Publié : {} colis={} partition={} offset={}",
                                    message.topic(), message.cle(),
                                    resultat.getRecordMetadata().partition(),
                                    resultat.getRecordMetadata().offset());
                        }
                    });
        } catch (RuntimeException e) {
            log.error("[Saga] Événement {} non publié (colis {}) : {}", message.topic(), message.cle(), e.getMessage());
        }
    }
}
