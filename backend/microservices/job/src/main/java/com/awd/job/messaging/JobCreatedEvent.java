package com.awd.job.messaging;

import java.time.LocalDate;

/**
 * Message envoyé dans RabbitMQ à chaque création de job.
 * candidat possède un record identique pour le relire.
 */
public record JobCreatedEvent(
        Long id,
        String name,
        String description,
        boolean available,
        LocalDate date,
        String category
) {
}