package com.quickship.clients.config;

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

    /** Le même exchange que service-expeditions : la déclaration est idempotente. */
    @Bean
    public TopicExchange quickshipExchange(@Value("${quickship.messaging.exchange}") String nom) {
        return new TopicExchange(nom, true, false);
    }

    /** Messages en JSON. */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}