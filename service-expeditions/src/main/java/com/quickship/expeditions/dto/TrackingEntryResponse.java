package com.quickship.expeditions.dto;

import com.quickship.expeditions.entity.TrackingEntry;

import java.time.LocalDateTime;

/**
 * Un jalon de suivi renvoyé au client.
 */
public record TrackingEntryResponse(
        Long id,
        LocalDateTime date,
        String localisation,
        String commentaire
) {

    public static TrackingEntryResponse fromEntity(TrackingEntry jalon) {
        return new TrackingEntryResponse(
                jalon.getId(),
                jalon.getDate(),
                jalon.getLocalisation(),
                jalon.getCommentaire()
        );
    }
}