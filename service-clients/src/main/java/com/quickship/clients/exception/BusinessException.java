package com.quickship.clients.exception;

/**
 * Levée quand une règle métier est violée (email déjà utilisé, plafond insuffisant...).
 * Elle sera transformée en réponse HTTP 409 Conflict.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}