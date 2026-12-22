package com.quickship.reseau.repository;

import com.quickship.reseau.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/** V8 : accès aux réservations de places. */
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    boolean existsByShipmentId(Long shipmentId);

    Optional<Reservation> findByShipmentId(Long shipmentId);

    /**
     * Compensation idempotente : RESERVEE → LIBEREE en une requête conditionnelle.
     * 1 = la place est à rendre, 0 = rien à faire (pas de réservation, ou déjà libérée).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Reservation r SET r.statut = com.quickship.reseau.entity.StatutReservation.LIBEREE
            WHERE r.shipmentId = :shipmentId AND r.statut = com.quickship.reseau.entity.StatutReservation.RESERVEE
            """)
    int liberer(@Param("shipmentId") Long shipmentId);
}
