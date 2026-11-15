package com.quickship.expeditions.client;

import com.quickship.expeditions.exception.BusinessException;
import com.quickship.expeditions.exception.ResourceNotFoundException;
import com.quickship.expeditions.exception.ServiceIndisponibleException;
import feign.RetryableException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.springframework.cloud.client.circuitbreaker.NoFallbackAvailableException;

import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

/**
 * Traduit la cause d'un échec d'appel Feign en exception claire pour le client.
 * Les erreurs métier (404, 409) sont transmises telles quelles.
 */
public final class FallbackSupport {

    private FallbackSupport() {
    }

    public static RuntimeException traduire(Throwable cause, String service) {
        Throwable t = cause;
        while ((t instanceof ExecutionException || t instanceof CompletionException
                || t instanceof NoFallbackAvailableException) && t.getCause() != null) {
            t = t.getCause();
        }

        if (t instanceof ResourceNotFoundException introuvable) {
            return introuvable;                         // 404 : réponse normale du service
        }
        if (t instanceof BusinessException regle) {
            return regle;                               // 409 : règle métier
        }
        if (t instanceof CallNotPermittedException) {
            return new ServiceIndisponibleException(service
                    + " : circuit ouvert, appel bloqué sans attendre. Réessayez dans quelques secondes.");
        }
        if (t instanceof TimeoutException) {
            return new ServiceIndisponibleException(service + " ne répond pas dans le délai de 4 secondes");
        }
        if (t instanceof RetryableException) {
            return new ServiceIndisponibleException(service + " injoignable (après nouvelles tentatives)");
        }
        if (t instanceof ServiceIndisponibleException indisponible) {
            return indisponible;
        }
        return new ServiceIndisponibleException(service + " indisponible : " + t.getMessage());
    }
}