package com.quickship.expeditions.controller;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Observer l'état des circuits (pour les tests et la démonstration).
 */
@RestController
@RequestMapping("/api/resilience")
@RequiredArgsConstructor
public class ResilienceController {

    private final CircuitBreakerRegistry registry;

    /** GET /api/resilience/circuits : état et compteurs de chaque circuit */
    @GetMapping("/circuits")
    public List<Map<String, Object>> circuits() {
        return registry.getAllCircuitBreakers().stream()
                .sorted(Comparator.comparing(CircuitBreaker::getName))
                .map(circuit -> {
                    CircuitBreaker.Metrics m = circuit.getMetrics();
                    Map<String, Object> ligne = new LinkedHashMap<>();
                    ligne.put("nom", circuit.getName());
                    ligne.put("etat", circuit.getState().name());
                    ligne.put("tauxEchec", m.getFailureRate());          // -1 si moins de 3 appels
                    ligne.put("appelsReussis", m.getNumberOfSuccessfulCalls());
                    ligne.put("appelsEnEchec", m.getNumberOfFailedCalls());
                    ligne.put("appelsBloques", m.getNumberOfNotPermittedCalls());
                    return ligne;
                })
                .toList();
    }
}