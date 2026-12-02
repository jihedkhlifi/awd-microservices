package esprit.canditature.controller;

import esprit.canditature.dto.ApplicationDetails;
import esprit.canditature.dto.ApplicationRequest;
import esprit.canditature.dto.ApplicationResponse;
import esprit.canditature.dto.ApplicationUpdateRequest;
import esprit.canditature.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/mic3/candidature/applications")
public class ApplicationController {

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    /** Liste, filtres optionnels candidateId et jobId (identifiants seulement, aucun appel Feign). */
    @GetMapping
    public List<ApplicationResponse> findAll(@RequestParam(required = false) Long candidateId,
                                             @RequestParam(required = false) Long jobId) {
        return service.findAll(candidateId, jobId);
    }

    /** Une candidature enrichie avec le candidat et le job (2 appels Feign). */
    @GetMapping("/{id}")
    public ApplicationDetails findById(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    /** Postuler à un job (règles 1 à 5) -> 201 Created. */
    @PostMapping
    public ResponseEntity<ApplicationResponse> create(@Valid @RequestBody ApplicationRequest request) {
        ApplicationResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    /** Modifier la motivation ou la date. */
    @PutMapping("/{id}")
    public ApplicationResponse update(@PathVariable("id") Long id,
                                      @Valid @RequestBody ApplicationUpdateRequest request) {
        return service.update(id, request);
    }

    /** Retirer une candidature -> 204 No Content. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
