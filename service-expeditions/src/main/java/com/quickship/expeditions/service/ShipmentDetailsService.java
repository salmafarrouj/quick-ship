package com.quickship.expeditions.service;

import com.quickship.expeditions.dto.ColisVueResponse;
import com.quickship.expeditions.exception.ResourceNotFoundException;
import com.quickship.expeditions.vue.ColisVueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * V8.2 (CQRS) : la consultation lit la vue colis_vue, maintenue par la projection.
 * Avant (V4-V8.1) : trois appels Feign (clients, reseau, réclamations) avec Resilience4j et dégradation.
 * Maintenant : une seule lecture locale, qui marche même si service-clients et service-reseau sont arrêtés.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShipmentDetailsService {

    private final ColisVueRepository colisVueRepository;

    public ColisVueResponse parId(Long id) {
        return colisVueRepository.findById(id)
                .map(ColisVueResponse::fromEntity)
                .orElseThrow(() -> new ResourceNotFoundException("Colis introuvable avec l'id " + id));
    }

    public ColisVueResponse parNumeroSuivi(String numeroSuivi) {
        return colisVueRepository.findByNumeroSuivi(numeroSuivi.trim().toUpperCase())
                .map(ColisVueResponse::fromEntity)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun colis avec le numéro de suivi " + numeroSuivi));
    }

    public List<ColisVueResponse> parClient(Long customerId) {
        return colisVueRepository.findByCustomerIdOrderByIdDesc(customerId).stream()
                .map(ColisVueResponse::fromEntity)
                .toList();
    }
}
