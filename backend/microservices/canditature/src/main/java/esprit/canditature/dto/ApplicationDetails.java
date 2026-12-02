package esprit.canditature.dto;

import esprit.canditature.entity.Application;

import java.time.LocalDate;

/**
 * Candidature enrichie (GET /applications/{id}) : elle assemble trois sources,
 * la base de candidature, le service CANDIDAT et le service JOB (composition d'API).
 */
public record ApplicationDetails(Long id, String motivation, LocalDate applicationDate,
                                 Candidate candidate, JobDto job) {

    public static ApplicationDetails of(Application a, Candidate candidate, JobDto job) {
        return new ApplicationDetails(a.getId(), a.getMotivation(), a.getApplicationDate(), candidate, job);
    }
}
