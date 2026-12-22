package com.quickship.notification.inbox;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/** V8.1 : accès à la table processed_event. */
public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {
}
