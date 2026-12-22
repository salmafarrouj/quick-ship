package com.quickship.expeditions.messaging;

import com.quickship.contratevent.commun.ColisPayload;
import com.quickship.expeditions.entity.Shipment;

/**
 * V8 : fabrique le ColisPayload (le colis figé du contrat) à partir de l'entité.
 * Seuls les champs que service-expeditions possède sont remplis ; l'e-mail et la tournée restent null.
 */
public final class ColisPayloads {

    private ColisPayloads() {
    }

    public static ColisPayload depuis(Shipment colis) {
        String dateCreation = colis.getJalons().isEmpty() ? null : colis.getJalons().get(0).getDate().toString();
        return new ColisPayload(
                colis.getId(),
                colis.getNumeroSuivi(),
                colis.getCustomerId(),
                colis.getRouteId(),
                colis.getDestinataireNom(),
                colis.getAdresseDestinataire(),
                colis.getPoids(),
                colis.getMontantTransport(),
                dateCreation,
                colis.getStatut().name(),
                null, null, null, null, null);
    }
}
