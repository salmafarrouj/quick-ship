package com.quickship.notification.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ côté consommateur : files, liaisons et file d'erreurs.
 */
@Configuration
public class RabbitConfig {

    public static final String FILE_COLIS = "notification.colis";
    public static final String FILE_RECLAMATIONS = "notification.reclamations";
    public static final String EXCHANGE_ERREURS = "quickship.dlx";
    public static final String FILE_ERREURS = "notification.dlq";

    @Value("${quickship.messaging.exchange}")
    private String nomExchange;

    /** L'exchange où publient les producteurs (déclaration idempotente). */
    @Bean
    public TopicExchange quickshipExchange() {
        return new TopicExchange(nomExchange, true, false);
    }

    /** Exchange des messages en échec (Dead Letter Exchange). */
    @Bean
    public FanoutExchange exchangeErreurs() {
        return new FanoutExchange(EXCHANGE_ERREURS, true, false);
    }

    /** File durable des événements de colis ; un message en échec part vers l'exchange d'erreurs. */
    @Bean
    public Queue fileColis() {
        return QueueBuilder.durable(FILE_COLIS).deadLetterExchange(EXCHANGE_ERREURS).build();
    }

    @Bean
    public Queue fileReclamations() {
        return QueueBuilder.durable(FILE_RECLAMATIONS).deadLetterExchange(EXCHANGE_ERREURS).build();
    }

    /** File d'erreurs : les messages qui ont échoué 3 fois, conservés pour analyse. */
    @Bean
    public Queue fileErreurs() {
        return QueueBuilder.durable(FILE_ERREURS).build();
    }

    /** colis.* : tous les événements de colis (colis.cree, colis.livre...). */
    @Bean
    public Binding liaisonColis() {
        return BindingBuilder.bind(fileColis()).to(quickshipExchange()).with("colis.*");
    }

    /** reclamation.* : tous les événements de réclamation. */
    @Bean
    public Binding liaisonReclamations() {
        return BindingBuilder.bind(fileReclamations()).to(quickshipExchange()).with("reclamation.*");
    }

    @Bean
    public Binding liaisonErreurs() {
        return BindingBuilder.bind(fileErreurs()).to(exchangeErreurs());
    }

    /**
     * Lecture des messages JSON. Le type Java est déduit du paramètre de la méthode @RabbitListener
     * (les classes du producteur n'existent pas dans ce service).
     */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        typeMapper.setTrustedPackages("*");
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}