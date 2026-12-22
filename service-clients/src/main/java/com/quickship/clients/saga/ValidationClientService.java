package com.quickship.clients.saga;

import com.quickship.clients.entity.Customer;
import com.quickship.clients.entity.StatutCustomer;
import com.quickship.clients.inbox.Inbox;
import com.quickship.clients.messaging.MessageSaga;
import com.quickship.clients.repository.CustomerRepository;
import com.quickship.contratevent.client.ColisClientRefuseEvent;
import com.quickship.contratevent.client.ColisClientValideEvent;
import com.quickship.contratevent.colis.ColisCreeEvent;
import com.quickship.contratevent.commun.ColisPayload;
import com.quickship.contratevent.commun.TopicsSaga;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * V8 : étape « client » de la saga. Sur colis.cree, vérifie que le compte expéditeur
 * existe, est ACTIF et que son crédit disponible couvre le montant du transport.
 * V8.1 : garde d'inbox en premier ; l'événement publié passe par l'outbox (même transaction).
 * Publie colis.client.valide (payload enrichi de l'e-mail du client) ou colis.client.refuse (avec le motif).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ValidationClientService {

    private final CustomerRepository customerRepository;
    private final ApplicationEventPublisher evenements;
    private final Inbox inbox;   // V8.1

    public void surColisCree(ColisCreeEvent e) {
        if (!inbox.premiereFois(e.eventId())) {
            return;
        }
        ColisPayload colis = e.colis();
        Optional<Customer> trouve = customerRepository.findById(colis.customerId());
        String cle = String.valueOf(colis.id());

        String motif = null;
        if (trouve.isEmpty()) {
            motif = "Compte expéditeur " + colis.customerId() + " introuvable";
        } else if (trouve.get().getStatut() != StatutCustomer.ACTIF) {
            motif = "Le compte expéditeur " + colis.customerId() + " est " + trouve.get().getStatut();
        } else {
            Customer client = trouve.get();
            BigDecimal disponible = client.getPlafondCredit().subtract(client.getEncours());
            if (colis.montantTransport().compareTo(disponible) > 0) {
                motif = "Crédit insuffisant : montant " + colis.montantTransport() + ", crédit disponible " + disponible;
            }
        }

        if (motif == null) {
            ColisPayload enrichi = colis.avecClient(trouve.get().getEmail(), trouve.get().getNom());
            evenements.publishEvent(new MessageSaga(TopicsSaga.CLIENT_VALIDE, cle, ColisClientValideEvent.depuis(e, enrichi)));
            log.info("[Saga] Colis {} : compte {} validé → colis.client.valide", colis.id(), colis.customerId());
        } else {
            evenements.publishEvent(new MessageSaga(TopicsSaga.CLIENT_REFUSE, cle, ColisClientRefuseEvent.depuis(e, colis, motif)));
            log.info("[Saga] Colis {} : compte refusé ({}) → colis.client.refuse", colis.id(), motif);
        }
    }
}
