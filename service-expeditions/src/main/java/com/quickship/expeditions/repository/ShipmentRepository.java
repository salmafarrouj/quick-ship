package com.quickship.expeditions.repository;

import com.quickship.expeditions.entity.Shipment;
import com.quickship.expeditions.entity.StatutColis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShipmentRepository extends JpaRepository<Shipment, Long> {

    Optional<Shipment> findByNumeroSuivi(String numeroSuivi);

    boolean existsByNumeroSuivi(String numeroSuivi);

    List<Shipment> findByCustomerId(Long customerId);

    List<Shipment> findByStatut(StatutColis statut);

    List<Shipment> findByCustomerIdAndStatut(Long customerId, StatutColis statut);

    List<Shipment> findByRouteId(Long routeId);

    /** V6 : retrouver le colis déjà créé avec cette clé d'idempotence. */
    Optional<Shipment> findByCleIdempotence(String cleIdempotence);
}