package com.quickship.expeditions.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Réponse de repli quand un appel à service-reseau échoue
 * (service arrêté, délai dépassé, circuit ouvert).
 */
@Slf4j
@Component
public class RouteClientFallbackFactory implements FallbackFactory<RouteClient> {

    @Override
    public RouteClient create(Throwable cause) {
        RuntimeException erreur = FallbackSupport.traduire(cause, "service-reseau");
        log.warn("Fallback service-reseau : {}", erreur.getMessage());

        return new RouteClient() {
            @Override
            public RouteDto findById(Long id) {
                throw erreur;
            }

            @Override
            public RouteDto reserverPlace(Long id) {
                throw erreur;
            }

            @Override
            public RouteDto libererPlace(Long id) {
                throw erreur;
            }
        };
    }
}