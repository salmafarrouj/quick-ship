package com.quickship.clients.dto;

import com.quickship.clients.entity.Claim;
import com.quickship.clients.entity.StatutClaim;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Une réclamation renvoyée au client.
 */
public record ClaimResponse(
        Long id,
        Long customerId,
        Long shipmentId,
        String description,
        BigDecimal montant,
        StatutClaim statut,
        LocalDateTime dateOuverture
) {

    public static ClaimResponse fromEntity(Claim claim) {
        return new ClaimResponse(
                claim.getId(),
                claim.getCustomer().getId(),
                claim.getShipmentId(),
                claim.getDescription(),
                claim.getMontant(),
                claim.getStatut(),
                claim.getDateOuverture()
        );
    }
}