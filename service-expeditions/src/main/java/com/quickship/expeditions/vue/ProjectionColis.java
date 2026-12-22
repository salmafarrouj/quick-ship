package com.quickship.expeditions.vue;

import com.quickship.contratevent.client.ColisClientRefuseEvent;
import com.quickship.contratevent.client.ColisClientValideEvent;
import com.quickship.contratevent.colis.ColisAnnuleEvent;
import com.quickship.contratevent.commun.TopicsSaga;
import com.quickship.contratevent.reseau.ColisPlaceRefuseeEvent;
import com.quickship.contratevent.reseau.ColisPlaceReserveeEvent;
import com.quickship.expeditions.messaging.EvenementColis;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.listener.AbstractConsumerSeekAware;
import org.springframework.stereotype.Component;

/**
 * V8.2 : la PROJECTION. Elle a son propre groupe de consommateurs (service-expeditions-projection),
 * indépendant de la saga : elle lit les mêmes faits sans rien changer au côté écriture.
 * Les 5 faits de la saga : client.valide, client.refuse, place.reservee, place.refusee, colis.annule ;
 * plus les faits V7 du cycle de vie (départ, livraison, retour, perte) pour que la vue reste à jour.
 * AbstractConsumerSeekAware : permet de relire les topics depuis le début (reconstruction de la vue).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectionColis extends AbstractConsumerSeekAware {

    public static final String GROUPE = "service-expeditions-projection";

    private final ProjectionService projection;

    @KafkaListener(id = "projection-client-valide", groupId = GROUPE, topics = TopicsSaga.CLIENT_VALIDE,
            properties = "spring.json.value.default.type=com.quickship.contratevent.client.ColisClientValideEvent")
    public void clientValide(ColisClientValideEvent e) {
        projection.appliquer(e.colis().id(), e.colis().numeroSuivi(), "EN_ATTENTE_PLACE", e.colis(), null, TopicsSaga.CLIENT_VALIDE);
    }

    @KafkaListener(id = "projection-client-refuse", groupId = GROUPE, topics = TopicsSaga.CLIENT_REFUSE,
            properties = "spring.json.value.default.type=com.quickship.contratevent.client.ColisClientRefuseEvent")
    public void clientRefuse(ColisClientRefuseEvent e) {
        projection.appliquer(e.colis().id(), e.colis().numeroSuivi(), "ANNULE", e.colis(), e.motif(), TopicsSaga.CLIENT_REFUSE);
    }

    @KafkaListener(id = "projection-place-reservee", groupId = GROUPE, topics = TopicsSaga.PLACE_RESERVEE,
            properties = "spring.json.value.default.type=com.quickship.contratevent.reseau.ColisPlaceReserveeEvent")
    public void placeReservee(ColisPlaceReserveeEvent e) {
        projection.appliquer(e.colis().id(), e.colis().numeroSuivi(), "CONFIRME", e.colis(), null, TopicsSaga.PLACE_RESERVEE);
    }

    @KafkaListener(id = "projection-place-refusee", groupId = GROUPE, topics = TopicsSaga.PLACE_REFUSEE,
            properties = "spring.json.value.default.type=com.quickship.contratevent.reseau.ColisPlaceRefuseeEvent")
    public void placeRefusee(ColisPlaceRefuseeEvent e) {
        projection.appliquer(e.colis().id(), e.colis().numeroSuivi(), "ANNULE", e.colis(), e.motif(), TopicsSaga.PLACE_REFUSEE);
    }

    @KafkaListener(id = "projection-colis-annule", groupId = GROUPE, topics = TopicsSaga.COLIS_ANNULE,
            properties = "spring.json.value.default.type=com.quickship.contratevent.colis.ColisAnnuleEvent")
    public void colisAnnule(ColisAnnuleEvent e) {
        projection.appliquer(e.colis().id(), e.colis().numeroSuivi(), "ANNULE", e.colis(), e.motif(), TopicsSaga.COLIS_ANNULE);
    }

    /** Faits V7 du cycle de vie (topic quickship.colis.events) : départ, livraison, retour, perte. */
    @KafkaListener(id = "projection-cycle-de-vie", groupId = GROUPE, topics = "${quickship.kafka.topic.colis}",
            properties = "spring.json.value.default.type=com.quickship.expeditions.messaging.EvenementColis")
    public void cycleDeVie(EvenementColis e) {
        String cible = switch (e.type()) {
            case DEPART -> "EN_TRANSIT";
            case LIVRE -> "LIVRE";
            case RETOUR -> "RETOUR";
            case PERTE -> "PERDU";
            default -> null;    // CREE (V7) : la vue naît déjà dans le POST
        };
        if (cible != null) {
            projection.appliquer(e.shipmentId(), e.numeroSuivi(), cible, null, e.detail(), e.type().getCode());
        }
    }
}
