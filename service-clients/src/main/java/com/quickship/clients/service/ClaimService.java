package com.quickship.clients.service;

import com.quickship.clients.client.ShipmentClient;
import com.quickship.clients.client.ShipmentDto;
import com.quickship.clients.dto.ClaimRequest;
import com.quickship.clients.dto.ClaimResponse;
import com.quickship.clients.entity.Claim;
import com.quickship.clients.entity.Customer;
import com.quickship.clients.entity.StatutClaim;
import com.quickship.clients.exception.BusinessException;
import com.quickship.clients.exception.ResourceNotFoundException;
import com.quickship.clients.messaging.EvenementReclamation;
import com.quickship.clients.messaging.TypeEvenementReclamation;
import com.quickship.clients.repository.ClaimRepository;
import com.quickship.clients.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * Logique métier des réclamations.
 * V5 : ouverture, acceptation et rejet sont annoncés dans RabbitMQ (après le commit).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ClaimService {

    /** Seuls ces statuts de colis ouvrent droit à une réclamation. */
    private static final Set<String> STATUTS_RECLAMABLES = Set.of("RETOUR", "PERDU");

    private final ClaimRepository claimRepository;
    private final CustomerRepository customerRepository;
    private final ShipmentClient shipmentClient;
    private final ApplicationEventPublisher evenements;   // V5

    /** Liste les réclamations, avec filtres optionnels. */
    @Transactional(readOnly = true)
    public List<ClaimResponse> search(Long customerId, Long shipmentId, StatutClaim statut) {
        return claimRepository.search(customerId, shipmentId, statut).stream()
                .map(ClaimResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClaimResponse findById(Long id) {
        return ClaimResponse.fromEntity(getClaimOrThrow(id));
    }

    /**
     * Ouvre une réclamation (manuellement, ou automatiquement par service-expeditions) :
     * 1. pas déjà de réclamation pour ce colis
     * 2. le colis existe (service-expeditions) et il est RETOUR ou PERDU
     * 3. le compte expéditeur du colis existe ici
     * 4. montant = montant du transport du colis (calculé côté serveur)
     * 5. V5 : événement reclamation.ouverte publié après le commit
     */
    public ClaimResponse create(ClaimRequest request) {
        // 1. Une seule réclamation par colis
        if (claimRepository.existsByShipmentId(request.shipmentId())) {
            throw new BusinessException("Une réclamation existe déjà pour le colis " + request.shipmentId());
        }

        // 2. Vérification du colis auprès de service-expeditions (404 transmis sinon)
        ShipmentDto colis = shipmentClient.findById(request.shipmentId());
        if (!STATUTS_RECLAMABLES.contains(colis.statut())) {
            throw new BusinessException("Une réclamation ne peut être ouverte que pour un colis RETOUR ou PERDU "
                    + "(colis " + colis.numeroSuivi() + " : " + colis.statut() + ")");
        }

        // 3. Le compte expéditeur du colis
        Customer customer = customerRepository.findById(colis.customerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Compte expéditeur introuvable avec l'id " + colis.customerId()));

        // 4. Création : montant recopié depuis le colis
        Claim claim = Claim.builder()
                .customer(customer)
                .shipmentId(colis.id())
                .description(request.description().trim())
                .montant(colis.montantTransport())
                .statut(StatutClaim.OUVERTE)
                .dateOuverture(LocalDateTime.now())
                .build();

        Claim enregistree;
        try {
            enregistree = claimRepository.saveAndFlush(claim);
        } catch (DataIntegrityViolationException doublon) {
            // Deux demandes simultanées pour le même colis : la contrainte unique a bloqué la seconde
            throw new BusinessException("Une réclamation existe déjà pour le colis " + request.shipmentId());
        }

        // 5. V5 : annonce de l'ouverture
        evenements.publishEvent(EvenementReclamation.de(enregistree, TypeEvenementReclamation.OUVERTE));
        return ClaimResponse.fromEntity(enregistree);
    }

    /** OUVERTE → ACCEPTEE */
    public ClaimResponse accepter(Long id) {
        return decider(id, StatutClaim.ACCEPTEE, TypeEvenementReclamation.ACCEPTEE);
    }

    /** OUVERTE → REJETEE */
    public ClaimResponse rejeter(Long id) {
        return decider(id, StatutClaim.REJETEE, TypeEvenementReclamation.REJETEE);
    }

    private ClaimResponse decider(Long id, StatutClaim decision, TypeEvenementReclamation typeEvenement) {
        Claim claim = getClaimOrThrow(id);
        if (claim.getStatut() != StatutClaim.OUVERTE) {
            throw new BusinessException("La réclamation " + id + " est déjà " + claim.getStatut());
        }
        claim.setStatut(decision);
        Claim enregistree = claimRepository.save(claim);

        // V5 : annonce de la décision
        evenements.publishEvent(EvenementReclamation.de(enregistree, typeEvenement));
        return ClaimResponse.fromEntity(enregistree);
    }

    private Claim getClaimOrThrow(Long id) {
        return claimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réclamation introuvable avec l'id " + id));
    }
}