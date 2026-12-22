package com.quickship.expeditions.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickship.contratevent.commun.EnveloppeEvenement;
import com.quickship.expeditions.outbox.OutboxEvent;
import com.quickship.expeditions.outbox.OutboxEventRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * V8.1 : Transactional Outbox.
 * 1. enregistrer() : appelé DANS la transaction métier (publishEvent est synchrone) : l'événement est
 *    sérialisé une seule fois en JSON et écrit dans outbox_event (statut 0). Commit = effet + événement, ou rien.
 * 2. Juste après le commit : envoi immédiat à Kafka ; quand Kafka confirme (ack), la ligne passe à 1
 *    dans une transaction séparée.
 * 3. relayer() : toutes les 5 s, renvoie les lignes restées à 0 depuis plus de 10 s (Kafka arrêté,
 *    service redémarré...). Livraison « au moins une fois » : les doublons sont filtrés par l'inbox.
 */
@Slf4j
@Component
public class PublicateurSaga {

    private static final int AGE_MINIMUM_SECONDES = 10;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxEventRepository outbox;
    private final ObjectMapper objectMapper;

    public PublicateurSaga(KafkaTemplate<String, String> kafkaTemplate, OutboxEventRepository outbox,
                           ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.outbox = outbox;
        this.objectMapper = objectMapper;
    }

    @EventListener
    public void enregistrer(MessageSaga message) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("[Outbox] " + message.topic() + " doit être publié dans une transaction");
        }
        EnveloppeEvenement enveloppe = (EnveloppeEvenement) message.evenement();
        OutboxEvent ligne = outbox.save(OutboxEvent.builder()
                .eventId(enveloppe.eventId())
                .clePartition(message.cle())
                .topic(message.topic())
                .payload(enJson(message.evenement()))
                .statut(OutboxEvent.A_ENVOYER)
                .creeLe(LocalDateTime.now())
                .build());
        log.info("[Outbox] Écrit : {} colis={} eventId={} (statut 0)", ligne.getTopic(), ligne.getClePartition(), ligne.getEventId());

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                envoyer(ligne);
            }
        });
    }

    /** Envoi immédiat après le commit. En cas d'échec, la ligne reste à 0 : le relais réessaiera. */
    private void envoyer(OutboxEvent ligne) {
        try {
            kafkaTemplate.send(ligne.getTopic(), ligne.getClePartition(), ligne.getPayload())
                    .whenComplete((resultat, erreur) -> {
                        if (erreur != null) {
                            log.warn("[Outbox] Envoi de {} (eventId={}) en échec : le relais réessaiera ({})",
                                    ligne.getTopic(), ligne.getEventId(), erreur.getMessage());
                        } else {
                            outbox.marquerEnvoye(ligne.getId(), LocalDateTime.now());
                            log.info("[Outbox] Envoyé : {} colis={} partition={} offset={} (statut 1)",
                                    ligne.getTopic(), ligne.getClePartition(),
                                    resultat.getRecordMetadata().partition(), resultat.getRecordMetadata().offset());
                        }
                    });
        } catch (RuntimeException e) {
            log.warn("[Outbox] Kafka injoignable pour {} (eventId={}) : le relais réessaiera", ligne.getTopic(), ligne.getEventId());
        }
    }

    /** Le relais planifié : rattrape les lignes restées à 0. */
    @Scheduled(fixedDelay = 5000, initialDelay = 10000)
    public void relayer() {
        List<OutboxEvent> enRetard = outbox.findTop100ByStatutAndCreeLeBeforeOrderByIdAsc(
                OutboxEvent.A_ENVOYER, LocalDateTime.now().minusSeconds(AGE_MINIMUM_SECONDES));
        for (OutboxEvent ligne : enRetard) {
            try {
                kafkaTemplate.send(ligne.getTopic(), ligne.getClePartition(), ligne.getPayload()).get(5, TimeUnit.SECONDS);
                outbox.marquerEnvoye(ligne.getId(), LocalDateTime.now());
                log.info("[Outbox] Relais : {} colis={} eventId={} renvoyé (statut 1)", ligne.getTopic(), ligne.getClePartition(), ligne.getEventId());
            } catch (Exception e) {
                log.warn("[Outbox] Relais : Kafka toujours injoignable, {} ligne(s) en attente", enRetard.size());
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                return;
            }
        }
    }

    private String enJson(Object evenement) {
        try {
            return objectMapper.writeValueAsString(evenement);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Sérialisation impossible de " + evenement.getClass().getSimpleName(), e);
        }
    }
}
