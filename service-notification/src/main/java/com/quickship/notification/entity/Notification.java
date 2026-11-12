package com.quickship.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Historique : une notification envoyée (ou à envoyer) à un client.
 */
@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Routing key de l'événement d'origine : colis.livre, reclamation.acceptee... */
    @Column(nullable = false)
    private String typeEvenement;

    /** Numéro de suivi du colis ou « Réclamation n » */
    private String reference;

    @Column(nullable = false)
    private Long customerId;

    private String destinataireNom;

    private String destinataireEmail;

    @Column(nullable = false)
    private String sujet;

    @Column(nullable = false, length = 2000)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutEnvoi statutEnvoi;

    @Column(nullable = false)
    private LocalDateTime dateCreation;

    private LocalDateTime dateEnvoi;

    /** Raison de l'échec d'envoi, le cas échéant */
    private String erreur;
}