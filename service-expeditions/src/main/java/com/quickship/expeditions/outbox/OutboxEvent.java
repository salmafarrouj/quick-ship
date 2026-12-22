package com.quickship.expeditions.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * V8.1 : table outbox_event. L'événement est écrit ici DANS LA MÊME TRANSACTION que l'effet métier,
 * puis envoyé à Kafka après le commit. Il ne peut donc plus être perdu si Kafka est arrêté.
 * statut : 0 = à envoyer, 1 = envoyé (Kafka a confirmé la réception).
 */
@Entity
@Table(name = "outbox_event")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OutboxEvent {

    public static final int A_ENVOYER = 0;
    public static final int ENVOYE = 1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** eventId de l'enveloppe : unique, un même événement n'est jamais écrit deux fois. */
    @Column(name = "event_id", nullable = false, unique = true)
    private UUID eventId;

    /** Clé Kafka (id du colis). */
    @Column(name = "cle_partition", nullable = false, length = 100)
    private String clePartition;

    @Column(nullable = false, length = 100)
    private String topic;

    /** L'événement déjà sérialisé en JSON, une seule fois, au moment de l'écriture. */
    @Lob
    @Column(nullable = false)
    private String payload;

    @Column(nullable = false)
    private int statut;

    @Column(name = "cree_le", nullable = false)
    private LocalDateTime creeLe;

    @Column(name = "envoye_le")
    private LocalDateTime envoyeLe;
}
