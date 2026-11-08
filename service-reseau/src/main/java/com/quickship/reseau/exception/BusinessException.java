package com.quickship.reseau.exception;

/**
 * Levée quand une règle métier est violée (tournée pleine, déjà partie...).
 * Elle sera transformée en réponse HTTP 409 Conflict.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}