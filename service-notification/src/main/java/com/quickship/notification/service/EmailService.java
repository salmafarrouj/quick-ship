package com.quickship.notification.service;

import com.quickship.notification.entity.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Envoi des emails par SMTP : Mailpit en V7 (localhost:1025), ou Gmail via les variables d'environnement.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${quickship.notification.email.actif:false}")
    private boolean actif;

    /** V7 : adresse de l'expéditeur (Mailpit n'a pas d'identifiant ; avec Gmail c'est MAIL_USERNAME). */
    @Value("${quickship.notification.email.expediteur:notifications@quickship.local}")
    private String expediteur;

    @Value("${quickship.notification.email.redirection:}")
    private String redirection;

    /**
     * Envoie l'email de la notification.
     * @return true si l'email est parti, false si l'envoi est désactivé
     * @throws org.springframework.mail.MailException si le serveur SMTP refuse ou ne répond pas
     */
    public boolean envoyer(Notification notification) {
        if (!actif) {
            log.info("Envoi d'email désactivé (MAIL_ACTIF) : notification {} non envoyée", notification.getId());
            return false;
        }

        boolean modeDemo = redirection != null && !redirection.isBlank();
        String destinataire = modeDemo ? redirection : notification.getDestinataireEmail();
        String corps = modeDemo
                ? "[Mode démonstration – destinataire réel : " + notification.getDestinataireNom()
                  + " <" + notification.getDestinataireEmail() + ">]\n\n" + notification.getMessage()
                : notification.getMessage();

        SimpleMailMessage email = new SimpleMailMessage();
        email.setFrom(expediteur);
        email.setTo(destinataire);
        email.setSubject(notification.getSujet());
        email.setText(corps);

        mailSender.send(email);
        log.info("Email envoyé à {} : {}", destinataire, notification.getSujet());
        return true;
    }
}