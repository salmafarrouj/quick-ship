package com.quickship.notification.service;

import com.quickship.notification.client.CustomerClient;
import com.quickship.notification.client.CustomerDto;
import com.quickship.notification.dto.NotificationResponse;
import com.quickship.notification.entity.Notification;
import com.quickship.notification.entity.StatutEnvoi;
import com.quickship.notification.exception.ResourceNotFoundException;
import com.quickship.notification.inbox.Inbox;
import com.quickship.notification.messaging.RedacteurMessages.Contenu;
import com.quickship.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Enregistre les notifications, envoie les emails et permet de consulter l'historique.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final CustomerClient customerClient;
    private final EmailService emailService;
    private final Inbox inbox;   // V8.1

    /**
     * Crée la notification d'un événement puis envoie l'email.
     * - Si service-clients ne répond pas : l'exception remonte, Kafka réessaie (3 fois), puis log ERROR.
     * - Si l'email échoue : la notification est gardée avec le statut ECHEC (pas de nouvel essai,
     *   pour ne pas créer de doublon).
     */
    public Notification enregistrer(String typeEvenement, Long customerId, String reference, Contenu contenu) {
        CustomerDto client = customerClient.findById(customerId);
        return creerEtEnvoyer(typeEvenement, customerId, reference, client.nom(), client.email(), contenu);
    }

    /**
     * V8 : notification de la saga. L'e-mail arrive dans l'événement (payload enrichi par service-clients) :
     * aucun appel à service-clients. Si l'e-mail est absent (compte refusé avant l'enrichissement),
     * on tente de le retrouver ; sinon la notification est abandonnée (il n'y a personne à prévenir).
     */
    public void enregistrerSaga(UUID eventId, String typeEvenement, Long customerId, String reference, String email, Contenu contenu) {
        // V8.1 : garde d'inbox : un événement rejoué n'envoie jamais un 2e e-mail
        if (!inbox.premiereFois(eventId)) {
            return;
        }
        String nom = null;
        if (email == null) {
            try {
                CustomerDto client = customerClient.findById(customerId);
                nom = client.nom();
                email = client.email();
            } catch (RuntimeException e) {
                log.info("[Saga] Pas d'e-mail pour le client {} ({}) : notification {} non envoyée",
                        customerId, e.getMessage(), typeEvenement);
                return;
            }
        }
        creerEtEnvoyer(typeEvenement, customerId, reference, nom, email, contenu);
    }

    private Notification creerEtEnvoyer(String typeEvenement, Long customerId, String reference,
                                        String nom, String email, Contenu contenu) {
        Notification notification = Notification.builder()
                .typeEvenement(typeEvenement)
                .reference(reference)
                .customerId(customerId)
                .destinataireNom(nom)
                .destinataireEmail(email)
                .sujet(contenu.sujet())
                .message(contenu.corps())
                .statutEnvoi(StatutEnvoi.NON_ENVOYEE)
                .dateCreation(LocalDateTime.now())
                .build();

        Notification enregistree = notificationRepository.save(notification);

        try {
            if (emailService.envoyer(enregistree)) {
                enregistree.setStatutEnvoi(StatutEnvoi.ENVOYEE);
                enregistree.setDateEnvoi(LocalDateTime.now());
            }
        } catch (MailException e) {
            log.warn("Échec d'envoi de l'email de la notification {} : {}", enregistree.getId(), e.getMessage());
            enregistree.setStatutEnvoi(StatutEnvoi.ECHEC);
            enregistree.setErreur(tronquer(e.getMessage()));
        }

        log.info("Notification {} ({}) pour {} : {}",
                enregistree.getId(), enregistree.getStatutEnvoi(), email, contenu.sujet());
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

    /** La colonne « erreur » fait 255 caractères. */
    private static String tronquer(String texte) {
        if (texte == null) {
            return null;
        }
        return texte.length() <= 250 ? texte : texte.substring(0, 250) + "...";
    }
}