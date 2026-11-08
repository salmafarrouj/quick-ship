package com.quickship.reseau.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Une tournée de transport datée entre deux villes.
 */
@Entity
@Table(name = "routes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(name = "ville_depart", nullable = false, length = 100)
    private String villeDepart;

    @Column(name = "ville_arrivee", nullable = false, length = 100)
    private String villeArrivee;

    @Column(name = "date_depart", nullable = false)
    private LocalDate dateDepart;

    /** Durée estimée du trajet, en heures. */
    @Column(name = "duree_estimee", nullable = false)
    private int dureeEstimee;

    /** Nombre maximal de colis transportables sur cette tournée. */
    @Column(name = "capacite_colis", nullable = false)
    private int capaciteColis;

    /** V4 : nombre de places déjà réservées par des colis (0 à la création). */
    @Column(name = "colis_reserves", nullable = false)
    private int colisReserves;

    /** Places encore disponibles sur la tournée. */
    public int getPlacesDisponibles() {
        return capaciteColis - colisReserves;
    }
}