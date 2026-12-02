package esprit.canditature.Service;
import esprit.canditature.dto.*;
import esprit.canditature.entity.Application;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import java.util.List;
@RestController
@RequestMapping("/mic3/candidature")
public class CandidatureRestApi {
 private final ApplicationService service;
 public CandidatureRestApi(ApplicationService service){this.service=service;}
 @GetMapping("/hello") public String sayHello(){return "Hello Im microservice 3!";}
 @GetMapping("/candidat/{id}") public Candidate getCandidat(@PathVariable Long id){return service.getCandidat(id);}
 @GetMapping("/job/{id}") public JobResponse getJob(@PathVariable Long id){return service.getJob(id);}
 @GetMapping("/applications") public List<Application> list(@RequestParam(required=false) Long candidateId,@RequestParam(required=false) Long jobId){return service.list(candidateId,jobId);}
 @GetMapping("/applications/{id}") public CandidatureResponse detail(@PathVariable Long id){return service.detail(id);}
 @PostMapping("/applications") public ResponseEntity<Application> create(@Valid @RequestBody CandidatureRequest request){Application a=service.create(request);return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(a.getId()).toUri()).body(a);}
 @PutMapping("/applications/{id}") public Application update(@PathVariable Long id,@Valid @RequestBody UpdateRequest request){return service.update(id,request);}
 @DeleteMapping("/applications/{id}") public ResponseEntity<Void> delete(@PathVariable Long id){service.delete(id);return ResponseEntity.noContent().build();}
}
