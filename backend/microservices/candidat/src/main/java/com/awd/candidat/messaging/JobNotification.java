package com.awd.candidat.messaging;

import java.time.LocalDateTime;

/** Notification affichée chez le candidat à la réception d'un message. */
public record JobNotification(
        String message,
        JobCreatedEvent job,
        LocalDateTime receivedAt
) {
}