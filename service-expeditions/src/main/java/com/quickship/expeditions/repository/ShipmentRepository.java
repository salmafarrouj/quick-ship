package com.quickship.expeditions.repository;

import com.quickship.expeditions.entity.Shipment;
import com.quickship.expeditions.entity.StatutColis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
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

    /**
     * V8 : transition conditionnelle de la saga, en une seule requête SQL :
     * UPDATE shipments SET statut = cible WHERE id = ? AND statut IN (sources).
     * Renvoie 1 si la transition a eu lieu, 0 si le colis n'est plus dans un statut source
     * (message rejoué ou arrivé trop tard) : le message est alors ignoré.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Shipment s SET s.statut = :cible WHERE s.id = :id AND s.statut IN :sources")
    int transition(@Param("id") Long id,
                   @Param("cible") StatutColis cible,
                   @Param("sources") Collection<StatutColis> sources);
}
