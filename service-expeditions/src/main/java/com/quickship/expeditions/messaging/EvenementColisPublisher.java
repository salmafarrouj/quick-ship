package com.quickship.expeditions.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * V7 : publie les événements de colis dans Kafka (topic quickship.colis.events),
 * uniquement APRÈS la validation (commit) de la transaction locale.
 */
@Slf4j
@Component
public class EvenementColisPublisher {

    private final KafkaTemplate<String, EvenementColis> kafkaTemplate;
    private final String topic;

    public EvenementColisPublisher(KafkaTemplate<String, EvenementColis> kafkaTemplate,
                                   @Value("${quickship.kafka.topic.colis}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    /**
     * Appelé après le commit : le colis est déjà enregistré en base quand l'événement part.
     * Limite (comme dans le TP) : si Kafka est indisponible à cet instant, l'événement est perdu
     * mais le colis reste enregistré. Le pattern Transactional Outbox (V8) corrigera cette limite.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void publier(EvenementColis evenement) {
        // Clé = shipmentId : tous les événements d'un même colis vont dans la même partition (ordre garanti)
        String cle = evenement.cle();
        try {
            kafkaTemplate.send(topic, cle, evenement)
                    .whenComplete((resultat, erreur) -> {
                        if (erreur != null) {
                            log.error("[Kafka] Échec de publication de {} pour le colis {} (eventId={}) : {}",
                                    evenement.type().getCode(), evenement.numeroSuivi(),
                                    evenement.eventId(), erreur.getMessage());
                        } else {
                            log.info("[Kafka] Événement publié : {} colis={} partition={} offset={} eventId={}",
                                    evenement.type().getCode(), evenement.numeroSuivi(),
                                    resultat.getRecordMetadata().partition(),
                                    resultat.getRecordMetadata().offset(),
                                    evenement.eventId());
                        }
                    });
        } catch (RuntimeException e) {
            // Kafka injoignable : le métier n'est pas bloqué, on journalise seulement
            log.error("[Kafka] Événement {} non publié pour le colis {} : {}",
                    evenement.type().getCode(), evenement.numeroSuivi(), e.getMessage());
        }
    }
}