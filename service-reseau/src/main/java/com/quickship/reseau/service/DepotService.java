package com.quickship.reseau.service;

import com.quickship.reseau.dto.DepotRequest;
import com.quickship.reseau.dto.DepotResponse;
import com.quickship.reseau.entity.Depot;
import com.quickship.reseau.exception.ResourceNotFoundException;
import com.quickship.reseau.repository.DepotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Logique métier des dépôts logistiques.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class DepotService {

    private final DepotRepository depotRepository;

    /** Liste tous les dépôts, ou seulement ceux d'une ville si elle est précisée. */
    @Transactional(readOnly = true)
    public List<DepotResponse> findAll(String ville) {
        List<Depot> depots = (ville == null || ville.isBlank())
                ? depotRepository.findAll()
                : depotRepository.findByVilleIgnoreCase(ville);

        return depots.stream()
                .map(DepotResponse::fromEntity)
                .toList();
    }

    /** Renvoie un dépôt par son id, ou une erreur 404 s'il n'existe pas. */
    @Transactional(readOnly = true)
    public DepotResponse findById(Long id) {
        return DepotResponse.fromEntity(getDepotOrThrow(id));
    }

    /** Crée un nouveau dépôt. */
    public DepotResponse create(DepotRequest request) {
        Depot depot = Depot.builder()
                .nom(request.nom().trim())
                .ville(request.ville().trim())
                .capacite(request.capacite())
                .build();

        return DepotResponse.fromEntity(depotRepository.save(depot));
    }

    /** Modifie un dépôt existant. */
    public DepotResponse update(Long id, DepotRequest request) {
        Depot depot = getDepotOrThrow(id);

        depot.setNom(request.nom().trim());
        depot.setVille(request.ville().trim());
        depot.setCapacite(request.capacite());

        return DepotResponse.fromEntity(depotRepository.save(depot));
    }

    /** Supprime un dépôt. */
    public void delete(Long id) {
        Depot depot = getDepotOrThrow(id);
        depotRepository.delete(depot);
    }

    /** Méthode utilitaire : cherche le dépôt ou lève une exception 404. */
    private Depot getDepotOrThrow(Long id) {
        return depotRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Dépôt introuvable avec l'id " + id));
    }
}