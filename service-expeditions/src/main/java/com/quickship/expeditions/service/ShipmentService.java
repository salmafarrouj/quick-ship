package com.quickship.expeditions.service;

import com.quickship.contratevent.colis.ColisAnnuleEvent;
import com.quickship.contratevent.colis.ColisCreeEvent;
import com.quickship.contratevent.commun.EnveloppeEvenement;
import com.quickship.contratevent.commun.TopicsSaga;
import com.quickship.expeditions.dto.ShipmentRequest;
import com.quickship.expeditions.dto.ShipmentResponse;
import com.quickship.expeditions.entity.Shipment;
import com.quickship.expeditions.entity.StatutColis;
import com.quickship.expeditions.entity.TrackingEntry;
import com.quickship.expeditions.exception.BusinessException;
import com.quickship.expeditions.exception.ResourceNotFoundException;
import com.quickship.expeditions.messaging.ColisPayloads;
import com.quickship.expeditions.messaging.MessageSaga;
import com.quickship.expeditions.repository.ShipmentRepository;
import com.quickship.expeditions.vue.ColisVue;
import com.quickship.expeditions.vue.ColisVueRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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
    private final TarifCalculator tarifCalculator;
    private final ApplicationEventPublisher evenements;
    private final ColisVueRepository colisVueRepository;   // V8.2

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
     * - présent : on renvoie le colis déjà créé (aucun nouvel événement) ;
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
     * V8 : point d'entrée de la saga chorégraphiée. AUCUN appel à un autre service :
     * 1. le montant du transport est calculé ici (service-expeditions possède la tarification) ;
     * 2. le colis est enregistré EN_ATTENTE_CLIENT, avec sa clé d'idempotence (V8.2 : et sa ligne colis_vue) ;
     * 3. l'événement colis.cree est publié après le commit (correlationId = clé d'idempotence).
     * La suite se fait par événements : service-clients valide le compte, service-reseau réserve la place.
     * Le contrôleur répond 202 Accepted : la demande est acceptée, le résultat viendra plus tard.
     */
    public ShipmentResponse create(ShipmentRequest request, String cleIdempotence) {
        BigDecimal montant = tarifCalculator.calculer(request.poids());

        // correlationId du processus : la clé d'idempotence (générée si le client n'en envoie pas)
        String cle = (cleIdempotence != null) ? cleIdempotence : UUID.randomUUID().toString();

        try {
            Shipment shipment = Shipment.builder()
                    .customerId(request.customerId())
                    .destinataireNom(request.destinataireNom().trim())
                    .adresseDestinataire(request.adresseDestinataire().trim())
                    .poids(request.poids())
                    .routeId(request.routeId())
                    .montantTransport(montant)
                    .numeroSuivi(genererNumeroSuivi())
                    .statut(StatutColis.EN_ATTENTE_CLIENT)
                    .cleIdempotence(cle)
                    .build();

            shipment.ajouterJalon(TrackingEntry.builder()
                    .date(LocalDateTime.now())
                    .localisation("Quick-Ship")
                    .commentaire("Demande reçue (montant du transport : " + montant
                            + ") : vérification du compte expéditeur en cours")
                    .build());

            Shipment enregistre = shipmentRepository.saveAndFlush(shipment);

            // V8.2 : la vue de lecture naît dans la MÊME transaction que le colis (lisible dès la réponse 202)
            colisVueRepository.save(ColisVue.nouvelle(enregistre));

            ColisCreeEvent evenement = ColisCreeEvent.racine(cle, ColisPayloads.depuis(enregistre));
            evenements.publishEvent(new MessageSaga(TopicsSaga.COLIS_CREE,
                    String.valueOf(enregistre.getId()), evenement));

            log.info("[Saga] Colis {} enregistré EN_ATTENTE_CLIENT (correlationId={}, eventId={})",
                    enregistre.getNumeroSuivi(), cle, evenement.eventId());
            return ShipmentResponse.fromEntity(enregistre);

        } catch (DataIntegrityViolationException erreur) {
            // V6 : deux requêtes simultanées avec la même clé : la contrainte unique a bloqué la seconde
            if (cleIdempotence != null) {
                throw new BusinessException("Une création avec la clé d'idempotence " + cleIdempotence
                        + " est déjà en cours ou terminée : renvoyez la requête pour obtenir le colis");
            }
            throw erreur;
        }
    }

    /**
     * V8 : annulation demandée par le client, tant que le colis n'est pas parti.
     * Publie colis.annule : si une place était réservée, service-reseau la libère (compensation).
     */
    public ShipmentResponse annuler(Long id, String motif) {
        Shipment colis = getShipmentOrThrow(id);
        int lignes = shipmentRepository.transition(id, StatutColis.ANNULE,
                List.of(StatutColis.EN_ATTENTE_CLIENT, StatutColis.EN_ATTENTE_PLACE, StatutColis.CONFIRME));
        if (lignes == 0) {
            throw new BusinessException("Le colis " + colis.getNumeroSuivi() + " ne peut plus être annulé (statut "
                    + colis.getStatut() + ")");
        }

        Shipment annule = getShipmentOrThrow(id);
        annule.ajouterJalon(TrackingEntry.builder()
                .date(LocalDateTime.now())
                .localisation("Quick-Ship")
                .commentaire("Colis annulé à la demande du client : " + motif.trim())
                .build());
        Shipment enregistre = shipmentRepository.saveAndFlush(annule);

        ColisAnnuleEvent evenement = new ColisAnnuleEvent(EnveloppeEvenement.occurrence(), EnveloppeEvenement.VERSION,
                EnveloppeEvenement.maintenant(), enregistre.getCleIdempotence(), null,
                ColisPayloads.depuis(enregistre), motif.trim());
        evenements.publishEvent(new MessageSaga(TopicsSaga.COLIS_ANNULE, String.valueOf(id), evenement));

        log.info("[Saga] Colis {} annulé par le client : colis.annule publié", enregistre.getNumeroSuivi());
        return ShipmentResponse.fromEntity(enregistre);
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

    /** Numéro de suivi unique, ex : QS-2026-3F9A1C7B */
    private String genererNumeroSuivi() {
        String numero;
        do {
            numero = "QS-" + Year.now().getValue() + "-"
                    + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (shipmentRepository.existsByNumeroSuivi(numero));
        return numero;
    }

    private Shipment getShipmentOrThrow(Long id) {
        return shipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Colis introuvable avec l'id " + id));
    }
}
