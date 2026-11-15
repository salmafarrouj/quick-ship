package com.quickship.expeditions.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Réponse de repli quand un appel à service-clients échoue.
 */
@Slf4j
@Component
public class CustomerClientFallbackFactory implements FallbackFactory<CustomerClient> {

    @Override
    public CustomerClient create(Throwable cause) {
        RuntimeException erreur = FallbackSupport.traduire(cause, "service-clients");
        log.warn("Fallback service-clients : {}", erreur.getMessage());

        return new CustomerClient() {
            @Override
            public CustomerDto findById(Long id) {
                throw erreur;
            }

            @Override
            public CustomerDto verifierCredit(Long id, MontantDto montant) {
                throw erreur;
            }

            @Override
            public CustomerDto augmenterEncours(Long id, MontantDto montant) {
                throw erreur;
            }
        };
    }
}