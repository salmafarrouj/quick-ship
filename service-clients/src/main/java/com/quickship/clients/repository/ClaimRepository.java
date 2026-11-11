package com.quickship.clients.repository;

import com.quickship.clients.entity.Claim;
import com.quickship.clients.entity.StatutClaim;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Accès aux données des réclamations.
 */
@Repository
public interface ClaimRepository extends JpaRepository<Claim, Long> {

    /** Une réclamation existe-t-elle déjà pour ce colis ? */
    boolean existsByShipmentId(Long shipmentId);

    /** Recherche multi-critères : chaque filtre est optionnel (null = ignoré). */
    @Query("""
            SELECT c FROM Claim c
            WHERE (:customerId IS NULL OR c.customer.id = :customerId)
              AND (:shipmentId IS NULL OR c.shipmentId = :shipmentId)
              AND (:statut IS NULL OR c.statut = :statut)
            ORDER BY c.dateOuverture DESC
            """)
    List<Claim> search(@Param("customerId") Long customerId,
                       @Param("shipmentId") Long shipmentId,
                       @Param("statut") StatutClaim statut);
}