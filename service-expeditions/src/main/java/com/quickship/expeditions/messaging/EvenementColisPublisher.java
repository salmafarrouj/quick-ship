package com.quickship.expeditions.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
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

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;   // V8.1 : le producteur envoie du texte (StringSerializer)
    private final String topic;

    public EvenementColisPublisher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
                                   @Value("${quickship.kafka.topic.colis}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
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
            kafkaTemplate.send(topic, cle, enJson(evenement))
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

    /** V8.1 : même JSON qu'avant (le consommateur V7 ne voit aucune différence). */
    private String enJson(EvenementColis evenement) {
        try {
            return objectMapper.writeValueAsString(evenement);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Sérialisation impossible de l'événement " + evenement.eventId(), e);
        }
    }
}
