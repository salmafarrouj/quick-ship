package com.quickship.expeditions.exception;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Format JSON commun à toutes les erreurs renvoyées par l'API.
 */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> erreursValidation
) {
}