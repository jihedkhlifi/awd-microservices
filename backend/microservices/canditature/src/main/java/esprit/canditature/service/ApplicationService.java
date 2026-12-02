package esprit.canditature.service;

import esprit.canditature.dto.*;
import esprit.canditature.entity.Application;
import esprit.canditature.exception.BadRequestException;
import esprit.canditature.exception.ConflictException;
import esprit.canditature.exception.ResourceNotFoundException;
import esprit.canditature.feignClient.CandidatClient;
import esprit.canditature.feignClient.JobClient;
import esprit.canditature.repository.ApplicationRepository;
import feign.FeignException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Règles métier des candidatures.
 * Règles 1 à 3 : la donnée est dans un autre service -> appel Feign.
 * Règles 4 et 5 : la donnée est locale -> vérifiées en premier (aucun appel réseau inutile).
 *
 * Les autres FeignException (service arrêté, absent d'Eureka, JSON illisible) ne sont pas
 * attrapées ici : RemoteErrorHandler les traduit en 503 / 502.
 */
@Service
public class ApplicationService {

    private final ApplicationRepository repository;
    private final CandidatClient candidatClient;
    private final JobClient jobClient;

    public ApplicationService(ApplicationRepository repository, CandidatClient candidatClient, JobClient jobClient) {
        this.repository = repository;
        this.candidatClient = candidatClient;
        this.jobClient = jobClient;
    }

    // ------------------------------------------------------------------ lecture

    @Transactional(readOnly = true)
    public List<ApplicationResponse> findAll(Long candidateId, Long jobId) {
        List<Application> result;
        if (candidateId != null && jobId != null) {
            result = repository.findByCandidateIdAndJobId(candidateId, jobId);
        } else if (candidateId != null) {
            result = repository.findByCandidateId(candidateId);
        } else if (jobId != null) {
            result = repository.findByJobId(jobId);
        } else {
            result = repository.findAll();
        }
        // Liste : identifiants seulement (enrichir coûterait 2 appels x N lignes)
        return result.stream().map(ApplicationResponse::from).toList();
    }

    /** Détail enrichi : 1 lecture locale + 2 appels Feign (hors transaction : pas de connexion tenue pendant le réseau). */
    public ApplicationDetails findById(Long id) {
        Application application = getOrThrow(id);
        Candidate candidate = fetchCandidate(application.getCandidateId());
        JobDto job = fetchJob(application.getJobId());
        return ApplicationDetails.of(application, candidate, job);
    }

    // ------------------------------------------------------------------ écriture

    /** Pas de @Transactional ici : on ne garde pas une transaction ouverte pendant les appels Feign. */
    public ApplicationResponse create(ApplicationRequest request) {
        LocalDate date = request.applicationDate() != null ? request.applicationDate() : LocalDate.now();

        // Règle 5 (locale) : date non future -> 400
        checkNotFuture(date);

        // Règle 4 (locale) : une seule candidature par (candidat, job) -> 409
        if (repository.existsByCandidateIdAndJobId(request.candidateId(), request.jobId())) {
            throw new ConflictException("Le candidat " + request.candidateId()
                    + " a déjà postulé au job " + request.jobId());
        }

        // Règle 1 (Feign) : le candidat existe -> sinon 404 (et job n'est pas contacté)
        fetchCandidate(request.candidateId());

        // Règle 2 (Feign) : le job existe -> sinon 404
        JobDto job = fetchJob(request.jobId());

        // Règle 3 : le job est encore disponible -> sinon 409
        if (!job.available()) {
            throw new ConflictException("Le job " + request.jobId() + " n'est plus disponible");
        }

        Application application = new Application(request.candidateId(), request.jobId(),
                request.motivation().trim(), date);
        try {
            return ApplicationResponse.from(repository.saveAndFlush(application));
        } catch (DataIntegrityViolationException e) {
            // deux requêtes simultanées : la contrainte d'unicité (candidateId, jobId) protège la base
            throw new ConflictException("Le candidat " + request.candidateId()
                    + " a déjà postulé au job " + request.jobId());
        }
    }

    @Transactional
    public ApplicationResponse update(Long id, ApplicationUpdateRequest request) {
        Application application = getOrThrow(id);
        if (request.applicationDate() != null) {
            checkNotFuture(request.applicationDate());
            application.setApplicationDate(request.applicationDate());
        }
        if (request.motivation() != null) {
            application.setMotivation(request.motivation().trim());
        }
        return ApplicationResponse.from(application);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getOrThrow(id));
    }

    // ------------------------------------------------------------------ appels distants

    /** Règle 1 : un 404 de CANDIDAT devient une ResourceNotFoundException avec un message clair. */
    public Candidate fetchCandidate(Long candidateId) {
        try {
            return candidatClient.findById(candidateId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Candidat " + candidateId + " introuvable");
        }
    }

    /** Règle 2 : un 404 de JOB devient une ResourceNotFoundException avec un message clair. */
    public JobDto fetchJob(Long jobId) {
        try {
            return jobClient.findById(jobId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Job " + jobId + " introuvable");
        }
    }

    // ------------------------------------------------------------------ utilitaires

    private Application getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature " + id + " introuvable"));
    }

    private static void checkNotFuture(LocalDate date) {
        if (date.isAfter(LocalDate.now())) {
            throw new BadRequestException("applicationDate ne peut pas être dans le futur : " + date);
        }
    }
}
