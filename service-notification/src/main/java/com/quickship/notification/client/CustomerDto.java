package com.quickship.notification.client;

/**
 * Les informations du client utiles pour le prévenir (réponse de service-clients).
 */
public record CustomerDto(
        Long id,
        String nom,
        String email
) {
}