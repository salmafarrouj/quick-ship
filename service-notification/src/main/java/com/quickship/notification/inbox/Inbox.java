package com.quickship.notification.inbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * V8.1 : la garde d'inbox. Appelée EN PREMIER dans la transaction du traitement (MANDATORY) :
 * - false : événement déjà traité, on ne fait rien (silencieux, simple log) ;
 * - true  : première fois, la ligne processed_event est ajoutée et sera validée avec l'effet.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class Inbox {

    private final ProcessedEventRepository processedEventRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean premiereFois(UUID eventId) {
        if (processedEventRepository.existsById(eventId)) {
            log.info("[Inbox] Événement {} déjà traité : ignoré", eventId);
            return false;
        }
        processedEventRepository.save(new ProcessedEvent(eventId));
        return true;
    }
}
