package com.quickship.clients.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * V7 : publie les événements de réclamation dans Kafka (topic quickship.reclamations.events),
 * uniquement APRÈS la validation (commit) de la transaction locale.
 */
@Slf4j
@Component
public class EvenementReclamationPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;   // V8.1 : le producteur envoie du texte (StringSerializer)
    private final String topic;

    public EvenementReclamationPublisher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
                                         @Value("${quickship.kafka.topic.reclamations}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    /**
     * Appelé après le commit. Si Kafka est indisponible, l'événement est perdu
     * mais la réclamation reste enregistrée (limite corrigée par l'Outbox en V8).
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void publier(EvenementReclamation evenement) {
        // Clé = claimId : tous les événements d'une même réclamation vont dans la même partition
        String cle = evenement.cle();
        try {
            kafkaTemplate.send(topic, cle, enJson(evenement))
                    .whenComplete((resultat, erreur) -> {
                        if (erreur != null) {
                            log.error("[Kafka] Échec de publication de {} pour la réclamation {} (eventId={}) : {}",
                                    evenement.type().getCode(), evenement.claimId(),
                                    evenement.eventId(), erreur.getMessage());
                        } else {
                            log.info("[Kafka] Événement publié : {} réclamation={} partition={} offset={} eventId={}",
                                    evenement.type().getCode(), evenement.claimId(),
                                    resultat.getRecordMetadata().partition(),
                                    resultat.getRecordMetadata().offset(),
                                    evenement.eventId());
                        }
                    });
        } catch (RuntimeException e) {
            log.error("[Kafka] Événement {} non publié pour la réclamation {} : {}",
                    evenement.type().getCode(), evenement.claimId(), e.getMessage());
        }
    }

    /** V8.1 : même JSON qu'avant (le consommateur V7 ne voit aucune différence). */
    private String enJson(EvenementReclamation evenement) {
        try {
            return objectMapper.writeValueAsString(evenement);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Sérialisation impossible de l'événement " + evenement.eventId(), e);
        }
    }
}
