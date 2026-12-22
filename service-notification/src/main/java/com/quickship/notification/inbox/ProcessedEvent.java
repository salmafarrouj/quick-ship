package com.quickship.notification.inbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.domain.Persistable;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * V8.1 : table processed_event (inbox). Une ligne = un événement déjà traité par ce service.
 * Écrite dans la même transaction que l'effet : soit les deux sont enregistrés, soit aucun.
 */
@Entity
@Table(name = "processed_event")
public class ProcessedEvent implements Persistable<UUID> {

    @Id
    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(name = "traite_le", nullable = false)
    private LocalDateTime traiteLe;

    protected ProcessedEvent() {
    }

    public ProcessedEvent(UUID eventId) {
        this.eventId = eventId;
        this.traiteLe = LocalDateTime.now();
    }

    @Override
    public UUID getId() {
        return eventId;
    }

    public LocalDateTime getTraiteLe() {
        return traiteLe;
    }

    /** Toujours nouveau : save() fait un INSERT (un doublon concurrent viole la clé primaire). */
    @Override
    public boolean isNew() {
        return true;
    }
}
