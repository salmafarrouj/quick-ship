package com.quickship.expeditions.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** V8.1 : accès à la table outbox_event. */
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    /** Le relais : les événements pas encore envoyés, assez anciens pour que l'envoi immédiat ait eu sa chance. */
    List<OutboxEvent> findTop100ByStatutAndCreeLeBeforeOrderByIdAsc(int statut, LocalDateTime avant);

    /** Marque l'événement envoyé, dans SA PROPRE transaction (appelé quand Kafka a confirmé). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Modifying
    @Query("UPDATE OutboxEvent o SET o.statut = 1, o.envoyeLe = :le WHERE o.id = :id AND o.statut = 0")
    int marquerEnvoye(@Param("id") Long id, @Param("le") LocalDateTime le);

    long countByStatut(int statut);
}
