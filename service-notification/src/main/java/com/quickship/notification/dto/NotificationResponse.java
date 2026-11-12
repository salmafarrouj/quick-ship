package com.quickship.notification.dto;

import com.quickship.notification.entity.Notification;
import com.quickship.notification.entity.StatutEnvoi;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        String typeEvenement,
        String reference,
        Long customerId,
        String destinataireNom,
        String destinataireEmail,
        String sujet,
        String message,
        StatutEnvoi statutEnvoi,
        LocalDateTime dateCreation,
        LocalDateTime dateEnvoi,
        String erreur
) {
    public static NotificationResponse fromEntity(Notification n) {
        return new NotificationResponse(
                n.getId(), n.getTypeEvenement(), n.getReference(), n.getCustomerId(),
                n.getDestinataireNom(), n.getDestinataireEmail(), n.getSujet(), n.getMessage(),
                n.getStatutEnvoi(), n.getDateCreation(), n.getDateEnvoi(), n.getErreur());
    }
}