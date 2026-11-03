package com.quickship.clients.entity;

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

import java.math.BigDecimal;

/**
 * Un compte expéditeur (client qui envoie des colis).
 */
@Entity
@Table(name = "customers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    /** Montant dû par le client (somme des transports livrés non encore réglés). */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal encours;

    /** Montant maximal d'encours autorisé pour ce client. */
    @Column(name = "plafond_credit", nullable = false, precision = 12, scale = 2)
    private BigDecimal plafondCredit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutCustomer statut;
}