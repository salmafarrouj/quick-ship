package com.quickship.expeditions.service;

import com.quickship.expeditions.client.CustomerClient;
import com.quickship.expeditions.client.MontantDto;
import com.quickship.expeditions.client.RouteClient;
import com.quickship.expeditions.dto.JalonRequest;
import com.quickship.expeditions.dto.LivraisonRequest;
import com.quickship.expeditions.dto.MotifRequest;
import com.quickship.expeditions.dto.ShipmentResponse;
import com.quickship.expeditions.entity.Shipment;
import com.quickship.expeditions.entity.StatutColis;
import com.quickship.expeditions.entity.TrackingEntry;
import com.quickship.expeditions.event.ColisIncidentEvent;
import com.quickship.expeditions.exception.BusinessException;
import com.quickship.expeditions.exception.ResourceNotFoundException;
import com.quickship.expeditions.messaging.EvenementColis;
import com.quickship.expeditions.messaging.TypeEvenementColis;
import com.quickship.expeditions.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Cycle de vie d'un colis : départ, jalons, livraison, retour, perte.
 * V5 : chaque changement de statut est annoncé dans RabbitMQ (après le commit).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class CycleDeVieService {

    private final ShipmentRepository shipmentRepository;
    private final CustomerClient customerClient;
    private final RouteClient routeClient;
    private final ApplicationEventPublisher evenements;

    /** EN_ATTENTE → EN_TRANSIT : la tournée part avec le colis. */
    public ShipmentResponse depart(Long id) {
        Shipment colis = getShipmentOrThrow(id);
        changerStatut(colis, StatutColis.EN_TRANSIT);
        ajouterJalon(colis, "En route", "Départ de la tournée " + colis.getRouteId());

        ShipmentResponse reponse = enregistrer(colis);
        // V5
        evenements.publishEvent(EvenementColis.de(colis, TypeEvenementColis.DEPART,
                "Départ de la tournée " + colis.getRouteId()));
        return reponse;
    }

    /** Jalon intermédiaire pendant le transport (colis EN_TRANSIT uniquement). */
    public ShipmentResponse ajouterJalon(Long id, JalonRequest request) {
        Shipment colis = getShipmentOrThrow(id);

        if (colis.getStatut() != StatutColis.EN_TRANSIT) {
            throw new BusinessException("Un jalon ne peut être ajouté qu'à un colis EN_TRANSIT "
                    + "(colis " + colis.getNumeroSuivi() + " : " + colis.getStatut() + ")");
        }

        ajouterJalon(colis, request.localisation().trim(), request.commentaire());
        return enregistrer(colis);
    }

    /**
     * EN_TRANSIT → LIVRE, avec preuve de livraison.
     * Effets : encours du client augmenté du montant (service-clients),
     *          place libérée sur la tournée (service-reseau),
     *          V5 : événement colis.livre publié.
     */
    public ShipmentResponse livrer(Long id, LivraisonRequest request) {
        Shipment colis = getShipmentOrThrow(id);
        changerStatut(colis, StatutColis.LIVRE);

        String commentaire = "Livré, reçu par " + request.receptionnaire().trim()
                + (request.commentaire() != null && !request.commentaire().isBlank()
                ? " — " + request.commentaire().trim() : "");
        ajouterJalon(colis, colis.getAdresseDestinataire(), commentaire);

        // 1. Effet critique : si cet appel échoue, toute la transaction locale est annulée.
        customerClient.augmenterEncours(colis.getCustomerId(), new MontantDto(colis.getMontantTransport()));

        // 2. Libération de la place, sans annuler la livraison en cas d'échec.
        libererPlaceSansEchec(colis.getRouteId());

        ShipmentResponse reponse = enregistrer(colis);
        // V5
        evenements.publishEvent(EvenementColis.de(colis, TypeEvenementColis.LIVRE,
                "Reçu par " + request.receptionnaire().trim()));
        return reponse;
    }

    /** EN_TRANSIT → RETOUR : place libérée, réclamation ouverte automatiquement après le commit. */
    public ShipmentResponse retourner(Long id, MotifRequest request) {
        Shipment colis = getShipmentOrThrow(id);
        changerStatut(colis, StatutColis.RETOUR);
        ajouterJalon(colis, "Retour expéditeur", "Colis retourné : " + request.motif().trim());
        libererPlaceSansEchec(colis.getRouteId());

        ShipmentResponse reponse = enregistrer(colis);
        evenements.publishEvent(new ColisIncidentEvent(
                colis.getId(), colis.getNumeroSuivi(), StatutColis.RETOUR, request.motif().trim()));
        // V5
        evenements.publishEvent(EvenementColis.de(colis, TypeEvenementColis.RETOUR, request.motif().trim()));
        return reponse;
    }

    /** EN_TRANSIT → PERDU : place libérée, réclamation ouverte automatiquement après le commit. */
    public ShipmentResponse declarerPerte(Long id, MotifRequest request) {
        Shipment colis = getShipmentOrThrow(id);
        changerStatut(colis, StatutColis.PERDU);
        ajouterJalon(colis, "Inconnue", "Colis déclaré perdu : " + request.motif().trim());
        libererPlaceSansEchec(colis.getRouteId());

        ShipmentResponse reponse = enregistrer(colis);
        evenements.publishEvent(new ColisIncidentEvent(
                colis.getId(), colis.getNumeroSuivi(), StatutColis.PERDU, request.motif().trim()));
        // V5
        evenements.publishEvent(EvenementColis.de(colis, TypeEvenementColis.PERTE, request.motif().trim()));
        return reponse;
    }

    // ------------------------------------------------------------------ utilitaires

    /** Applique une transition, ou lève un 409 si elle est interdite par le cycle de vie. */
    private void changerStatut(Shipment colis, StatutColis cible) {
        if (!colis.getStatut().peutPasserA(cible)) {
            throw new BusinessException("Transition impossible pour le colis " + colis.getNumeroSuivi()
                    + " : " + colis.getStatut() + " → " + cible);
        }
        colis.setStatut(cible);
    }

    private void ajouterJalon(Shipment colis, String localisation, String commentaire) {
        colis.ajouterJalon(TrackingEntry.builder()
                .date(LocalDateTime.now())
                .localisation(localisation)
                .commentaire(commentaire)
                .build());
    }

    /** La place est libérée une seule fois : un statut final ne peut plus changer. */
    private void libererPlaceSansEchec(Long routeId) {
        try {
            routeClient.libererPlace(routeId);
        } catch (RuntimeException e) {
            log.error("Impossible de libérer la place sur la tournée {} : à régulariser", routeId, e);
        }
    }

    private ShipmentResponse enregistrer(Shipment colis) {
        return ShipmentResponse.fromEntity(shipmentRepository.saveAndFlush(colis));
    }

    private Shipment getShipmentOrThrow(Long id) {
        return shipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Colis introuvable avec l'id " + id));
    }
}