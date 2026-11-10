package com.quickship.expeditions.client;

import java.math.BigDecimal;

/**
 * Compte expéditeur tel que renvoyé par service-clients.
 * Copie locale du JSON : service-expeditions ne dépend pas du code de service-clients.
 */
public record CustomerDto(
        Long id,
        String nom,
        String email,
        BigDecimal encours,
        BigDecimal plafondCredit,
        BigDecimal creditDisponible,
        String statut
) {
}