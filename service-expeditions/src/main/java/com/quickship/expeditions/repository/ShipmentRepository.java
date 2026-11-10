package com.quickship.expeditions.repository;

import com.quickship.expeditions.entity.Shipment;
import com.quickship.expeditions.entity.StatutColis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Accès aux données des colis.
 */
@Repository
public interface ShipmentRepository extends JpaRepository<Shipment, Long> {

    /** Retrouver un colis par son numéro de suivi (suivi public). */
    Optional<Shipment> findByNumeroSuivi(String numeroSuivi);

    /** Le numéro de suivi est-il déjà utilisé ? */
    boolean existsByNumeroSuivi(String numeroSuivi);

    /** Tous les colis d'un expéditeur. */
    List<Shipment> findByCustomerId(Long customerId);

    /** Tous les colis d'un statut donné. */
    List<Shipment> findByStatut(StatutColis statut);

    /** Les colis d'un expéditeur ayant un statut donné. */
    List<Shipment> findByCustomerIdAndStatut(Long customerId, StatutColis statut);

    /** Tous les colis affectés à une tournée. */
    List<Shipment> findByRouteId(Long routeId);
}