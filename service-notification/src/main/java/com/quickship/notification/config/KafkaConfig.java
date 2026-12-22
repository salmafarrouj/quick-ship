package com.quickship.notification.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * V7 : gestion des erreurs du consommateur Kafka.
 * Remplace le « 3 essais puis file d'erreurs » de RabbitMQ (V5).
 */
@Slf4j
@Configuration
public class KafkaConfig {

    /**
     * Si le traitement d'un message échoue (ex : service-clients injoignable) :
     * 3 essais au total (1 + 2 nouveaux essais, espacés d'1 s, politique V8), puis le message est journalisé
     * et ignoré pour ne pas bloquer la partition. Il reste lisible dans le topic (rétention 7 jours).
     * Spring Boot branche automatiquement ce bean sur tous les @KafkaListener.
     */
    @Bean
    public DefaultErrorHandler errorHandler() {
        return new DefaultErrorHandler(
                (message, erreur) -> log.error("[Kafka] Message abandonné après 3 essais : topic={} partition={} offset={} cause={}",
                        message.topic(), message.partition(), message.offset(), erreur.getMessage()),
                new FixedBackOff(1000L, 2L));
    }
}