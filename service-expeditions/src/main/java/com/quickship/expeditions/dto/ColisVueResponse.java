package com.quickship.expeditions.dto;

import com.quickship.expeditions.vue.ColisVue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * V8.2 : ce que renvoient les GET de lecture. Tout vient de la table colis_vue :
 * aucun appel à service-clients ni à service-reseau (lecture autonome).
 */
public record ColisVueResponse(
        Long id,
        String numeroSuivi,
        String statut,
        String motif,
        Long customerId,
        String nomClient,
        String emailClient,
        String destinataireNom,
        String adresseDestinataire,
        double poids,
        BigDecimal montantTransport,
        Long routeId,
        String villeDepart,
        String villeArrivee,
        String dateDepart,
        LocalDateTime misAJourLe
) {
    public static ColisVueResponse fromEntity(ColisVue v) {
        return new ColisVueResponse(v.getId(), v.getNumeroSuivi(), v.getStatut(), v.getMotif(),
                v.getCustomerId(), v.getNomClient(), v.getEmailClient(),
                v.getDestinataireNom(), v.getAdresseDestinataire(), v.getPoids(), v.getMontantTransport(),
                v.getRouteId(), v.getVilleDepart(), v.getVilleArrivee(), v.getDateDepart(), v.getMisAJourLe());
    }
}
