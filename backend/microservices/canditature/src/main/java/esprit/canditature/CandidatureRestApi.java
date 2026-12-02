package esprit.canditature;

import esprit.canditature.dto.Candidate;
import esprit.canditature.dto.CandidatureRequest;
import esprit.canditature.dto.CandidatureResponse;
import esprit.canditature.entity.Candidature;
import esprit.canditature.feignClient.CandidatClient;
import esprit.canditature.service.CandidatureService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/mic3/candidature")
public class CandidatureRestApi {

    @Value("${server.port}")
    private String port;

    private final CandidatureService service;
    private final CandidatClient candidatClient;

    public CandidatureRestApi(CandidatureService service, CandidatClient candidatClient) {
        this.service = service;
        this.candidatClient = candidatClient;
    }

    @GetMapping("/hello")
    public String sayHello() {
        return "Hello from candidature on port " + port;
    }

    // Démonstration guidée : récupérer un candidat par son id
    @GetMapping("/candidat/{id}")
    public Candidate getCandidat(@PathVariable Long id) {
        return candidatClient.findById(id);
    }

    // POST : postuler à un job (règles 1 à 5)
    @PostMapping
    public ResponseEntity<CandidatureResponse> create(@RequestBody CandidatureRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(req));
    }

    // GET : liste, avec filtres optionnels candidateId et jobId
    @GetMapping
    public List<Candidature> findAll(@RequestParam(required = false) Long candidateId,
                                     @RequestParam(required = false) Long jobId) {
        return service.findAll(candidateId, jobId);
    }

    // GET : une candidature enrichie avec le candidat et le job (2 appels Feign)
    @GetMapping("/{id}")
    public CandidatureResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    // PUT : modifier la motivation ou la date
    @PutMapping("/{id}")
    public Candidature update(@PathVariable Long id, @RequestBody CandidatureRequest req) {
        return service.update(id, req);
    }

    // DELETE : retirer une candidature
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}