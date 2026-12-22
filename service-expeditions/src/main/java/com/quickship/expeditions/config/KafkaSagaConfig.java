package com.quickship.expeditions.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.util.backoff.FixedBackOff;

/**
 * V8 : politique d'échec du consommateur (imposée par le TP) :
 * 3 tentatives espacées d'1 seconde (1 + 2 nouveaux essais), puis log ERROR et message suivant.
 * V8.1 : @EnableScheduling active le relais de l'outbox (PublicateurSaga.relayer).
 */
@Slf4j
@Configuration
@EnableScheduling
public class KafkaSagaConfig {

    @Bean
    public DefaultErrorHandler errorHandler() {
        return new DefaultErrorHandler(
                (message, erreur) -> log.error("[Saga] Message abandonné après 3 tentatives : topic={} partition={} offset={} cause={}",
                        message.topic(), message.partition(), message.offset(), erreur.getMessage()),
                new FixedBackOff(1000L, 2L));
    }
}
