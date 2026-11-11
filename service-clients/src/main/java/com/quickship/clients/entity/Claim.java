package com.quickship.clients.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Une réclamation d'un client sur un colis retourné ou perdu.
 */
@Entity
@Table(name = "claims")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Le compte concerné : même service, même base → vraie relation JPA (colonne customer_id). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    /** Le colis concerné : il vit dans service-expeditions → simple identifiant.
     *  unique = true : une seule réclamation par colis. */
    @Column(name = "shipment_id", nullable = false, unique = true)
    private Long shipmentId;

    @Column(nullable = false, length = 500)
    private String description;

    /** Montant réclamé = montant du transport du colis, recopié par le serveur. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutClaim statut;

    @Column(name = "date_ouverture", nullable = false)
    private LocalDateTime dateOuverture;
}