package com.quickship.notification.exception;

import java.time.LocalDateTime;

/** Même format d'erreur que les autres services. */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path
) {
}