package esprit.canditature.service;

import esprit.canditature.dto.Candidate;
import esprit.canditature.dto.CandidatureRequest;
import esprit.canditature.dto.CandidatureResponse;
import esprit.canditature.dto.JobResponse;
import esprit.canditature.entity.Candidature;
import esprit.canditature.feignClient.CandidatClient;
import esprit.canditature.feignClient.JobClient;
import esprit.canditature.repository.CandidatureRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class CandidatureService {

    private final CandidatureRepository repo;
    private final CandidatClient candidatClient;
    private final JobClient jobClient;

    public CandidatureService(CandidatureRepository repo,
                              CandidatClient candidatClient,
                              JobClient jobClient) {
        this.repo = repo;
        this.candidatClient = candidatClient;
        this.jobClient = jobClient;
    }

    // ===================== CREATE (règles 1 à 5) =====================
    public CandidatureResponse create(CandidatureRequest req) {

        if (req.candidateId() == null || req.jobId() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "candidateId et jobId sont obligatoires");

        if (req.motivation() == null || req.motivation().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La motivation est obligatoire");

        // Règle 1 : le candidat doit exister (sinon Feign lève NotFound => 404)
        Candidate candidate = candidatClient.findById(req.candidateId());

        // Règle 2 : le job doit exister (sinon Feign lève NotFound => 404)
        JobResponse job = jobClient.findById(req.jobId());

        // Règle 3 : le job doit être disponible => sinon 409
        if (!Boolean.TRUE.equals(job.available()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ce job n'est plus disponible");

        // Règle 4 : une seule candidature par couple (candidat, job) => sinon 409
        if (repo.existsByCandidateIdAndJobId(req.candidateId(), req.jobId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le candidat a déjà postulé à ce job");

        // Règle 5 : la date ne peut pas être dans le futur => sinon 400
        LocalDate date = req.applicationDate() != null ? req.applicationDate() : LocalDate.now();
        if (date.isAfter(LocalDate.now()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La date de candidature ne peut pas être dans le futur");

        Candidature c = new Candidature();
        c.setCandidateId(req.candidateId());
        c.setJobId(req.jobId());
        c.setMotivation(req.motivation());
        c.setApplicationDate(date);

        return toResponse(repo.save(c), candidate, job);
    }

    // ===================== READ =====================
    public List<Candidature> findAll(Long candidateId, Long jobId) {
        if (candidateId != null && jobId != null)
            return repo.findByCandidateIdAndJobId(candidateId, jobId);
        if (candidateId != null)
            return repo.findByCandidateId(candidateId);
        if (jobId != null)
            return repo.findByJobId(jobId);
        return repo.findAll();
    }

    public CandidatureResponse findById(Long id) {
        Candidature c = getOrThrow(id);
        // 2 appels Feign pour enrichir la réponse
        Candidate candidate = candidatClient.findById(c.getCandidateId());
        JobResponse job = jobClient.findById(c.getJobId());
        return toResponse(c, candidate, job);
    }

    // ===================== UPDATE =====================
    public Candidature update(Long id, CandidatureRequest req) {
        Candidature c = getOrThrow(id);

        if (req.motivation() != null) {
            if (req.motivation().isBlank())
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La motivation est obligatoire");
            c.setMotivation(req.motivation());
        }

        if (req.applicationDate() != null) {
            if (req.applicationDate().isAfter(LocalDate.now()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La date de candidature ne peut pas être dans le futur");
            c.setApplicationDate(req.applicationDate());
        }

        return repo.save(c);
    }

    // ===================== DELETE =====================
    public void delete(Long id) {
        repo.delete(getOrThrow(id));
    }

    // ===================== Méthodes privées =====================
    private Candidature getOrThrow(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Candidature introuvable : " + id));
    }

    private CandidatureResponse toResponse(Candidature c, Candidate candidate, JobResponse job) {
        return new CandidatureResponse(c.getId(), c.getMotivation(),
                c.getApplicationDate(), candidate, job);
    }
}