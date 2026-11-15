package com.quickship.expeditions.service;

import com.quickship.expeditions.client.CustomerClient;
import com.quickship.expeditions.client.MontantDto;
import com.quickship.expeditions.client.RouteClient;
import com.quickship.expeditions.client.RouteDto;
import com.quickship.expeditions.dto.ShipmentRequest;
import com.quickship.expeditions.dto.ShipmentResponse;
import com.quickship.expeditions.entity.Shipment;
import com.quickship.expeditions.entity.StatutColis;
import com.quickship.expeditions.entity.TrackingEntry;
import com.quickship.expeditions.exception.BusinessException;
import com.quickship.expeditions.exception.ResourceNotFoundException;
import com.quickship.expeditions.messaging.EvenementColis;
import com.quickship.expeditions.messaging.TypeEvenementColis;
import com.quickship.expeditions.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Logique métier des colis.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final CustomerClient customerClient;
    private final RouteClient routeClient;
    private final TarifCalculator tarifCalculator;
    private final ApplicationEventPublisher evenements;   // V5

    /** Liste les colis, avec filtres optionnels par expéditeur et par statut. */
    @Transactional(readOnly = true)
    public List<ShipmentResponse> findAll(Long customerId, StatutColis statut) {
        List<Shipment> colis;
        if (customerId != null && statut != null) {
            colis = shipmentRepository.findByCustomerIdAndStatut(customerId, statut);
        } else if (customerId != null) {
            colis = shipmentRepository.findByCustomerId(customerId);
        } else if (statut != null) {
            colis = shipmentRepository.findByStatut(statut);
        } else {
            colis = shipmentRepository.findAll();
        }
        return colis.stream().map(ShipmentResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public ShipmentResponse findById(Long id) {
        return ShipmentResponse.fromEntity(getShipmentOrThrow(id));
    }

    /** Suivi d'un colis par son numéro de suivi. */
    @Transactional(readOnly = true)
    public ShipmentResponse findByNumeroSuivi(String numeroSuivi) {
        return shipmentRepository.findByNumeroSuivi(numeroSuivi.trim().toUpperCase())
                .map(ShipmentResponse::fromEntity)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucun colis avec le numéro de suivi " + numeroSuivi));
    }

    /**
     * V6 : la demande a-t-elle déjà été traitée avec cette clé d'idempotence ?
     * - vide : clé jamais vue, il faut créer le colis ;
     * - présent : on renvoie le colis déjà créé (aucun nouvel appel, aucune nouvelle réservation) ;
     * - 409 : la clé a déjà servi pour une demande différente.
     */
    @Transactional(readOnly = true)
    public Optional<ShipmentResponse> findByCleIdempotence(String cle, ShipmentRequest request) {
        return shipmentRepository.findByCleIdempotence(cle).map(existant -> {
            if (!memeDemande(existant, request)) {
                throw new BusinessException("La clé d'idempotence " + cle
                        + " a déjà été utilisée pour une autre demande (colis " + existant.getNumeroSuivi() + ")");
            }
            log.info("Requête rejouée avec la clé {} : colis {} renvoyé sans nouvelle création",
                    cle, existant.getNumeroSuivi());
            return ShipmentResponse.fromEntity(existant);
        });
    }

    /**
     * Accepte un nouveau colis :
     * 1. la tournée existe (service-reseau)
     * 2. l'adresse du destinataire est dans la ville d'arrivée de la tournée
     * 3. le montant du transport est calculé par le serveur
     * 4. le compte expéditeur est ACTIF et son crédit couvre le montant (service-clients)
     * 5. une place est réservée sur la tournée (service-reseau)
     * 6. le colis est enregistré EN_ATTENTE avec un premier jalon (et sa clé d'idempotence)
     *    (si l'enregistrement échoue, la place réservée est libérée : compensation)
     * 7. V5 : l'événement colis.cree est publié dans RabbitMQ après le commit
     */
    public ShipmentResponse create(ShipmentRequest request, String cleIdempotence) {
        // 1. La tournée existe (404 transmis par l'ErrorDecoder sinon)
        RouteDto route = routeClient.findById(request.routeId());

        // 2. La destination correspond à la ville d'arrivée
        verifierDestination(request.adresseDestinataire(), route);

        // 3. Montant calculé par le serveur
        BigDecimal montant = tarifCalculator.calculer(request.poids());

        // 4. Compte ACTIF et crédit suffisant (404 ou 409 transmis sinon)
        customerClient.verifierCredit(request.customerId(), new MontantDto(montant));

        // 5. Réservation d'une place, en dernier : c'est la seule étape qui modifie un autre service
        routeClient.reserverPlace(route.id());

        // 6. Enregistrement local, avec compensation en cas d'échec
        try {
            Shipment shipment = Shipment.builder()
                    .customerId(request.customerId())
                    .destinataireNom(request.destinataireNom().trim())
                    .adresseDestinataire(request.adresseDestinataire().trim())
                    .poids(request.poids())
                    .routeId(route.id())
                    .montantTransport(montant)
                    .numeroSuivi(genererNumeroSuivi())
                    .statut(StatutColis.EN_ATTENTE)
                    .cleIdempotence(cleIdempotence)                    // V6 (null si pas de clé)
                    .build();

            shipment.ajouterJalon(TrackingEntry.builder()
                    .date(LocalDateTime.now())
                    .localisation("Dépôt de " + route.villeDepart())
                    .commentaire("Colis enregistré sur la tournée « " + route.nom() + " » du "
                            + route.dateDepart() + " — montant du transport : " + montant)
                    .build());

            Shipment enregistre = shipmentRepository.saveAndFlush(shipment);

            // 7. V5 : annonce de la création (envoyée à RabbitMQ seulement après le commit)
            evenements.publishEvent(EvenementColis.de(enregistre, TypeEvenementColis.CREE,
                    "Tournée " + route.villeDepart() + " → " + route.villeArrivee() + " du " + route.dateDepart()));

            return ShipmentResponse.fromEntity(enregistre);

        } catch (RuntimeException erreur) {
            log.error("Échec de l'enregistrement du colis : libération de la place sur la tournée {}",
                    route.id(), erreur);
            libererPlaceSansEchec(route.id());

            // V6 : deux requêtes simultanées avec la même clé : la contrainte unique a bloqué la seconde
            if (cleIdempotence != null && erreur instanceof DataIntegrityViolationException) {
                throw new BusinessException("Une création avec la clé d'idempotence " + cleIdempotence
                        + " est déjà en cours ou terminée : renvoyez la requête pour obtenir le colis");
            }
            throw erreur;
        }
    }

    // ------------------------------------------------------------------ utilitaires

    /** V6 : la requête rejouée doit être identique à la demande d'origine. */
    private static boolean memeDemande(Shipment existant, ShipmentRequest request) {
        return existant.getCustomerId().equals(request.customerId())
                && existant.getRouteId().equals(request.routeId())
                && Double.compare(existant.getPoids(), request.poids()) == 0
                && existant.getDestinataireNom().equalsIgnoreCase(request.destinataireNom().trim())
                && existant.getAdresseDestinataire().equalsIgnoreCase(request.adresseDestinataire().trim());
    }

    /** L'adresse du destinataire doit mentionner la ville d'arrivée (sans tenir compte des accents). */
    private void verifierDestination(String adresse, RouteDto route) {
        if (!normaliser(adresse).contains(normaliser(route.villeArrivee()))) {
            throw new BusinessException("L'adresse du destinataire doit se trouver à "
                    + route.villeArrivee() + ", ville d'arrivée de la tournée " + route.id());
        }
    }

    /** Minuscules, sans accents : "Fès" et "fes" deviennent identiques. */
    private static String normaliser(String texte) {
        return Normalizer.normalize(texte, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .trim();
    }

    /** Numéro de suivi unique, ex : QS-2026-3F9A1C7B */
    private String genererNumeroSuivi() {
        String numero;
        do {
            numero = "QS-" + Year.now().getValue() + "-"
                    + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (shipmentRepository.existsByNumeroSuivi(numero));
        return numero;
    }

    /** Compensation : libère la place, sans masquer l'erreur d'origine si la libération échoue aussi. */
    private void libererPlaceSansEchec(Long routeId) {
        try {
            routeClient.libererPlace(routeId);
        } catch (RuntimeException e) {
            log.error("Compensation impossible : la place de la tournée {} reste réservée", routeId, e);
        }
    }

    private Shipment getShipmentOrThrow(Long id) {
        return shipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Colis introuvable avec l'id " + id));
    }
}