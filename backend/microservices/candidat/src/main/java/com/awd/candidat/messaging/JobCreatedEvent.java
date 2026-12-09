package com.awd.candidat.messaging;

import java.time.LocalDate;

/** Copie du message publié par job (mêmes noms de champs que le JSON). */
public record JobCreatedEvent(
        Long id,
        String name,
        String description,
        boolean available,
        LocalDate date,
        String category
) {
}