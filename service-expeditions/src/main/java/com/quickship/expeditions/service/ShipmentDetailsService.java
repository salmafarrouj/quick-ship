package com.quickship.expeditions.service;

import com.quickship.expeditions.client.ClaimClient;
import com.quickship.expeditions.client.ClaimDto;
import com.quickship.expeditions.client.CustomerClient;
import com.quickship.expeditions.client.CustomerDto;
import com.quickship.expeditions.client.RouteClient;
import com.quickship.expeditions.client.RouteDto;
import com.quickship.expeditions.dto.ShipmentDetailsResponse;
import com.quickship.expeditions.dto.TrackingEntryResponse;
import com.quickship.expeditions.entity.Shipment;
import com.quickship.expeditions.exception.ResourceNotFoundException;
import com.quickship.expeditions.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Consultation enrichie d'un colis : agrège les données de trois services.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShipmentDetailsService {

    private final ShipmentRepository shipmentRepository;
    private final CustomerClient customerClient;
    private final RouteClient routeClient;
    private final ClaimClient claimClient;

    /** Colis enrichi par son id. */
    public ShipmentDetailsResponse parId(Long id) {
        Shipment colis = shipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Colis introuvable avec l'id " + id));
        return composer(colis);
    }

    /** Colis enrichi par son numéro de suivi. */
    public ShipmentDetailsResponse parNumeroSuivi(String numeroSuivi) {
        Shipment colis = shipmentRepository.findByNumeroSuivi(numeroSuivi.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucun colis avec le numéro de suivi " + numeroSuivi));
        return composer(colis);
    }

    /** Assemble le DTO composé à partir des données locales et des appels Feign. */
    private ShipmentDetailsResponse composer(Shipment colis) {
        List<String> avertissements = new ArrayList<>();

        CustomerDto expediteur = recuperer(
                () -> customerClient.findById(colis.getCustomerId()),
                "l'expéditeur (service-clients)", avertissements);

        RouteDto tournee = recuperer(
                () -> routeClient.findById(colis.getRouteId()),
                "la tournée (service-reseau)", avertissements);

        List<ClaimDto> reclamations = recuperer(
                () -> claimClient.findByShipmentId(colis.getId()),
                "les réclamations (service-clients)", avertissements);

        List<TrackingEntryResponse> jalons = colis.getJalons().stream()
                .map(TrackingEntryResponse::fromEntity)
                .toList();

        return new ShipmentDetailsResponse(
                colis.getId(),
                colis.getNumeroSuivi(),
                colis.getStatut(),
                colis.getDestinataireNom(),
                colis.getAdresseDestinataire(),
                colis.getPoids(),
                colis.getMontantTransport(),
                expediteur,
                tournee,
                jalons,
                reclamations,
                avertissements
        );
    }

    /**
     * Dégradation gracieuse : si un service distant ne répond pas,
     * on renvoie null pour cette partie et on l'explique dans les avertissements.
     */
    private <T> T recuperer(Supplier<T> appel, String donnee, List<String> avertissements) {
        try {
            return appel.get();
        } catch (RuntimeException e) {
            log.warn("Impossible de récupérer {} : {}", donnee, e.getMessage());
            avertissements.add("Impossible de récupérer " + donnee + " : " + e.getMessage());
            return null;
        }
    }
}