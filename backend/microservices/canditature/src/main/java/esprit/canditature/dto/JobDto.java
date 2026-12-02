package esprit.canditature.dto;

import java.time.LocalDate;

/**
 * Vue de candidature sur une offre renvoyée par JOB (GET /api/jobs/{id}).
 * La clé "category" du JSON est ignorée : candidature n'en a pas besoin.
 */
public record JobDto(Long id, String name, String description, boolean available, LocalDate date) {
}
