package com.quickship.reseau.exception;

/**
 * Levée quand une ressource demandée (dépôt, tournée...) n'existe pas.
 * Elle sera transformée en réponse HTTP 404.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}