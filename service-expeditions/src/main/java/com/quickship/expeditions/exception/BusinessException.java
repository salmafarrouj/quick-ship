package com.quickship.expeditions.exception;

/**
 * Levée quand une règle métier est violée → 409 Conflict.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}