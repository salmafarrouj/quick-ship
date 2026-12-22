package com.quickship.expeditions.vue;

import com.quickship.expeditions.entity.Shipment;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * V8.2 (CQRS) : le modèle de LECTURE d'un colis, table colis_vue.
 * - naît dans la transaction du POST (statut EN_ATTENTE_CLIENT, rang 0) ;
 * - est mise à jour UNIQUEMENT par la projection (ProjectionColis), à partir des faits publiés dans Kafka ;
 * - contient déjà tout ce qu'affiche le GET : nom et e-mail du client, tournée... (aucun appel Feign).
 * Garde d'ordre : chaque statut a un rang ; la vue n'accepte qu'un rang plus grand (elle ne recule jamais).
 */
@Entity
@Table(name = "colis_vue")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ColisVue {

    /** Rang de chaque statut : un fait en retard (rang plus petit ou égal) est ignoré. */
    public static final Map<String, Integer> RANGS = Map.of(
            "EN_ATTENTE_CLIENT", 0,
            "EN_ATTENTE_PLACE", 1,
            "CONFIRME", 2,
            "ANNULE", 3,
            "EN_TRANSIT", 4,
            "LIVRE", 5,
            "RETOUR", 5,
            "PERDU", 5);

    /** Même identifiant que le colis (service-expeditions, côté écriture). */
    @Id
    private Long id;

    @Column(name = "numero_suivi", nullable = false, length = 30)
    private String numeroSuivi;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "nom_client", length = 100)
    private String nomClient;

    @Column(name = "email_client", length = 150)
    private String emailClient;

    @Column(name = "destinataire_nom", length = 100)
    private String destinataireNom;

    @Column(name = "adresse_destinataire", length = 255)
    private String adresseDestinataire;

    private double poids;

    @Column(name = "montant_transport", precision = 12, scale = 2)
    private BigDecimal montantTransport;

    @Column(name = "route_id")
    private Long routeId;

    @Column(name = "ville_depart", length = 100)
    private String villeDepart;

    @Column(name = "ville_arrivee", length = 100)
    private String villeArrivee;

    @Column(name = "date_depart", length = 20)
    private String dateDepart;

    @Column(nullable = false, length = 20)
    private String statut;

    /** Rang du statut actuel (voir RANGS). */
    @Column(nullable = false)
    private int rang;

    /** Motif d'un refus, d'une annulation, d'un retour... */
    @Column(length = 300)
    private String motif;

    @Column(name = "mis_a_jour_le", nullable = false)
    private LocalDateTime misAJourLe;

    /** Verrou optimiste : deux faits du même colis traités en même temps → l'un est rejoué (3 tentatives). */
    @Version
    private Long version;   // null à la création : save() fait un INSERT (persist)

    /** La vue initiale, créée dans la transaction du POST. */
    public static ColisVue nouvelle(Shipment colis) {
        return ColisVue.builder()
                .id(colis.getId())
                .numeroSuivi(colis.getNumeroSuivi())
                .customerId(colis.getCustomerId())
                .destinataireNom(colis.getDestinataireNom())
                .adresseDestinataire(colis.getAdresseDestinataire())
                .poids(colis.getPoids())
                .montantTransport(colis.getMontantTransport())
                .routeId(colis.getRouteId())
                .statut(colis.getStatut().name())
                .rang(RANGS.get(colis.getStatut().name()))
                .misAJourLe(LocalDateTime.now())
                .build();
    }
}
