package com.quickship.expeditions.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Un colis expédié : 1 expéditeur + 1 destinataire + 1 tournée + 1 numéro de suivi.
 */
@Entity
@Table(name = "shipments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant du compte expéditeur, qui vit dans service-clients. */
    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "destinataire_nom", nullable = false, length = 100)
    private String destinataireNom;

    @Column(name = "adresse_destinataire", nullable = false, length = 255)
    private String adresseDestinataire;

    /** Poids du colis, en kilogrammes. */
    @Column(nullable = false)
    private double poids;

    /** Identifiant de la tournée, qui vit dans service-reseau. */
    @Column(name = "route_id", nullable = false)
    private Long routeId;

    /** Montant du transport, calculé par le serveur. */
    @Column(name = "montant_transport", nullable = false, precision = 12, scale = 2)
    private BigDecimal montantTransport;

    /** Numéro de suivi unique, généré par le serveur (ex : QS-2026-000001). */
    @Column(name = "numero_suivi", nullable = false, unique = true, length = 30)
    private String numeroSuivi;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutColis statut;

    /**
     * V6 : clé d'idempotence envoyée par le client (en-tête Idempotency-Key).
     * Unique : une même demande ne peut pas créer deux colis. Facultative.
     */
    @Column(name = "cle_idempotence", unique = true, length = 255)
    private String cleIdempotence;

    /** Les jalons de suivi du colis, du plus ancien au plus récent. */
    @OneToMany(mappedBy = "shipment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("date ASC")
    @Builder.Default
    private List<TrackingEntry> jalons = new ArrayList<>();

    /** Ajoute un jalon de suivi en gardant les deux côtés de la relation cohérents. */
    public void ajouterJalon(TrackingEntry jalon) {
        jalon.setShipment(this);
        this.jalons.add(jalon);
    }
}