package com.quickship.expeditions.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ côté producteur.
 */
@Configuration
public class RabbitConfig {

    /** L'exchange de type topic où sont publiés tous les événements métier (déclaré automatiquement). */
    @Bean
    public TopicExchange quickshipExchange(@Value("${quickship.messaging.exchange}") String nom) {
        return new TopicExchange(nom, true, false);   // durable, pas d'auto-suppression
    }

    /** Les messages sont envoyés en JSON (au lieu de la sérialisation Java binaire). */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}