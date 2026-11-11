package com.quickship.clients.client;

import java.math.BigDecimal;

/**
 * Colis tel que renvoyé par service-expeditions (seuls les champs utiles ici).
 */
public record ShipmentDto(
        Long id,
        String numeroSuivi,
        String statut,
        Long customerId,
        BigDecimal montantTransport
) {
}