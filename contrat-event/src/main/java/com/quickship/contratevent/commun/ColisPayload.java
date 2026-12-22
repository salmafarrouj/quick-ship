package com.quickship.contratevent.commun;

import java.math.BigDecimal;

/**
 * V8 : la charge métier transportée par les sept événements de la saga (le colis figé).
 * Elle part incomplète et se remplit au fil du flux, chaque service n'ajoutant que ce qu'il possède :
 *  - service-expeditions (à la création) : id, numeroSuivi, customerId, routeId, destinataire, poids,
 *    montantTransport (il possède la tarification), dateCreation, statut ;
 *  - service-clients (client validé)     : emailClient, nomClient (V8.2) ;
 *  - service-reseau (place réservée)     : villeDepart, villeArrivee, dateDepart.
 * Les champs pas encore remplis valent null. L'ajout se fait par copie immuable, jamais par setter.
 */
public record ColisPayload(
        Long id,
        String numeroSuivi,
        Long customerId,
        Long routeId,
        String destinataireNom,
        String adresseDestinataire,
        Double poids,
        BigDecimal montantTransport,
        String dateCreation,
        String statut,
        String emailClient,
        String villeDepart,
        String villeArrivee,
        String dateDepart,
        /** V8.2 : nom de l'expéditeur, ajouté par service-clients (la vue CQRS n'appelle plus service-clients). */
        String nomClient
) {

    /** Copie immuable avec l'e-mail du client (ajouté par service-clients). */
    public ColisPayload avecEmailClient(String email) {
        return avecClient(email, nomClient);
    }

    /** V8.2 : copie immuable avec l'e-mail ET le nom du client (ajoutés par service-clients). */
    public ColisPayload avecClient(String email, String nom) {
        return new ColisPayload(id, numeroSuivi, customerId, routeId, destinataireNom, adresseDestinataire,
                poids, montantTransport, dateCreation, statut, email, villeDepart, villeArrivee, dateDepart, nom);
    }

    /** Copie immuable avec la tournée (ajoutée par service-reseau). */
    public ColisPayload avecTournee(String depart, String arrivee, String date) {
        return new ColisPayload(id, numeroSuivi, customerId, routeId, destinataireNom, adresseDestinataire,
                poids, montantTransport, dateCreation, statut, emailClient, depart, arrivee, date, nomClient);
    }

    /** Copie immuable avec le statut au moment de la publication (posé par service-expeditions). */
    public ColisPayload avecStatut(String nouveauStatut) {
        return new ColisPayload(id, numeroSuivi, customerId, routeId, destinataireNom, adresseDestinataire,
                poids, montantTransport, dateCreation, nouveauStatut, emailClient, villeDepart, villeArrivee, dateDepart, nomClient);
    }
}
