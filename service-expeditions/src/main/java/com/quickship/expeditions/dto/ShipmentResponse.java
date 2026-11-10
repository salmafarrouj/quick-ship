package com.quickship.expeditions.dto;

import com.quickship.expeditions.entity.Shipment;
import com.quickship.expeditions.entity.StatutColis;

import java.math.BigDecimal;
import java.util.List;

/**
 * Un colis renvoyé au client, avec ses jalons de suivi.
 */
public record ShipmentResponse(
        Long id,
        String numeroSuivi,
        StatutColis statut,
        Long customerId,
        String destinataireNom,
        String adresseDestinataire,
        double poids,
        Long routeId,
        BigDecimal montantTransport,
        List<TrackingEntryResponse> jalons
) {

    public static ShipmentResponse fromEntity(Shipment shipment) {
        return new ShipmentResponse(
                shipment.getId(),
                shipment.getNumeroSuivi(),
                shipment.getStatut(),
                shipment.getCustomerId(),
                shipment.getDestinataireNom(),
                shipment.getAdresseDestinataire(),
                shipment.getPoids(),
                shipment.getRouteId(),
                shipment.getMontantTransport(),
                shipment.getJalons().stream()
                        .map(TrackingEntryResponse::fromEntity)
                        .toList()
        );
    }
}