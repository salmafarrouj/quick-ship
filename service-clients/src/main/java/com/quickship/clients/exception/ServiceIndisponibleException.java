package com.quickship.clients.exception;

/**
 * Levée quand un service distant est arrêté ou injoignable → 503 Service Unavailable.
 */
public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String message) {
        super(message);
    }
}