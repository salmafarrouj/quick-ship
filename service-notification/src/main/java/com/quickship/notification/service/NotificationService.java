package com.quickship.notification.service;

import com.quickship.notification.client.CustomerClient;
import com.quickship.notification.client.CustomerDto;
import com.quickship.notification.dto.NotificationResponse;
import com.quickship.notification.entity.Notification;
import com.quickship.notification.entity.StatutEnvoi;
import com.quickship.notification.exception.ResourceNotFoundException;
import com.quickship.notification.messaging.RedacteurMessages.Contenu;
import com.quickship.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Enregistre les notifications et permet de consulter l'historique.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final CustomerClient customerClient;

    /**
     * Crée la notification d'un événement.
     * Si service-clients ne répond pas, l'exception remonte : RabbitMQ réessaie (3 fois), puis DLQ.
     */
    public Notification enregistrer(String typeEvenement, Long customerId, String reference, Contenu contenu) {
        CustomerDto client = customerClient.findById(customerId);

        Notification notification = Notification.builder()
                .typeEvenement(typeEvenement)
                .reference(reference)
                .customerId(customerId)
                .destinataireNom(client.nom())
                .destinataireEmail(client.email())
                .sujet(contenu.sujet())
                .message(contenu.corps())
                .statutEnvoi(StatutEnvoi.NON_ENVOYEE)
                .dateCreation(LocalDateTime.now())
                .build();

        Notification enregistree = notificationRepository.save(notification);
        log.info("Notification {} enregistrée pour {} : {}",
                enregistree.getId(), client.email(), contenu.sujet());
        return enregistree;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> findAll(Long customerId) {
        List<Notification> liste = (customerId == null)
                ? notificationRepository.findAllByOrderByDateCreationDesc()
                : notificationRepository.findByCustomerIdOrderByDateCreationDesc(customerId);
        return liste.stream().map(NotificationResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public NotificationResponse findById(Long id) {
        return notificationRepository.findById(id)
                .map(NotificationResponse::fromEntity)
                .orElseThrow(() -> new ResourceNotFoundException("Notification introuvable avec l'id " + id));
    }
}