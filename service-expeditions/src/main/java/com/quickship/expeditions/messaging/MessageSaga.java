package com.quickship.expeditions.messaging;

/**
 * V8 : un événement de la saga à publier dans Kafka après le commit.
 * @param topic      le topic (voir TopicsSaga)
 * @param cle        la clé Kafka : l'id du colis (un colis = une partition = un ordre)
 * @param evenement  l'événement du module contrat-event
 */
public record MessageSaga(String topic, String cle, Object evenement) {
}
