package com.quickship.expeditions.config;

import com.quickship.expeditions.exception.BusinessException;
import com.quickship.expeditions.exception.ResourceNotFoundException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Réglages Resilience4j appliqués à tous les appels Feign de service-expeditions.
 * Chaque méthode Feign a son propre circuit, ex : "RouteClient#findById(Long)".
 */
@Slf4j
@Configuration
public class ResilienceConfig {

    /** Circuit Breaker : quand couper, combien de temps, comment réessayer. */
    static CircuitBreakerConfig configCircuitBreaker() {
        return CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(6)                              // on regarde les 6 derniers appels
                .minimumNumberOfCalls(3)                           // au moins 3 appels avant de juger
                .failureRateThreshold(50)                          // OPEN si >= 50 % d'échecs
                .waitDurationInOpenState(Duration.ofSeconds(15))   // reste OPEN 15 s
                .permittedNumberOfCallsInHalfOpenState(2)          // 2 appels d'essai en HALF_OPEN
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                // Les erreurs métier ne sont pas des pannes : le service a bien répondu
                .ignoreExceptions(BusinessException.class, ResourceNotFoundException.class)
                .build();
    }

    /** Timeout : un appel distant plus long que 4 s est abandonné. */
    static TimeLimiterConfig configTimeLimiter() {
        return TimeLimiterConfig.custom()
                .timeoutDuration(Duration.ofSeconds(4))
                .cancelRunningFuture(true)
                .build();
    }

    /** Registre des circuits, avec un journal de chaque changement d'état. */
    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry() {
        CircuitBreakerRegistry registry = CircuitBreakerRegistry.of(configCircuitBreaker());
        registry.getEventPublisher().onEntryAdded(evenement -> {
            CircuitBreaker circuit = evenement.getAddedEntry();
            circuit.getEventPublisher().onStateTransition(transition ->
                    log.warn("Circuit breaker {} : {}", circuit.getName(), transition.getStateTransition()));
        });
        return registry;
    }

    @Bean
    public TimeLimiterRegistry timeLimiterRegistry() {
        return TimeLimiterRegistry.of(configTimeLimiter());
    }

    /** Applique la même configuration à tous les circuits créés par Spring Cloud. */
    @Bean
    public Customizer<Resilience4JCircuitBreakerFactory> configurationParDefaut() {
        return factory -> factory.configureDefault(id -> new Resilience4JConfigBuilder(id)
                .circuitBreakerConfig(configCircuitBreaker())
                .timeLimiterConfig(configTimeLimiter())
                .build());
    }
}