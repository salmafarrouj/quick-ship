package com.quickship.expeditions.exception;

/**
 * Levée quand une ressource (colis, client, tournée) n'existe pas → 404.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}