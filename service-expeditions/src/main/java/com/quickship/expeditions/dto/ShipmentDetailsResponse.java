package com.quickship.expeditions.dto;

import com.quickship.expeditions.client.ClaimDto;
import com.quickship.expeditions.client.CustomerDto;
import com.quickship.expeditions.client.RouteDto;
import com.quickship.expeditions.entity.StatutColis;

import java.math.BigDecimal;
import java.util.List;

/**
 * Vue enrichie d'un colis : données locales + données agrégées
 * depuis service-clients et service-reseau via OpenFeign.
 */
public record ShipmentDetailsResponse(
        Long id,
        String numeroSuivi,
        StatutColis statut,
        String destinataireNom,
        String adresseDestinataire,
        double poids,
        BigDecimal montantTransport,

        /** Le compte expéditeur (service-clients). */
        CustomerDto expediteur,

        /** La tournée (service-reseau). */
        RouteDto tournee,

        /** Le suivi du colis (base locale). */
        List<TrackingEntryResponse> jalons,

        /** Les réclamations du colis (service-clients). */
        List<ClaimDto> reclamations,

        /** Les données qui n'ont pas pu être récupérées (service arrêté...). Vide si tout va bien. */
        List<String> avertissements
) {
}