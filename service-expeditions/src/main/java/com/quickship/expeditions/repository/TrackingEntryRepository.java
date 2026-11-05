package com.quickship.expeditions.repository;

import com.quickship.expeditions.entity.TrackingEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Accès aux données des jalons de suivi.
 */
@Repository
public interface TrackingEntryRepository extends JpaRepository<TrackingEntry, Long> {

    /** Les jalons d'un colis, du plus ancien au plus récent. */
    List<TrackingEntry> findByShipmentIdOrderByDateAsc(Long shipmentId);
}