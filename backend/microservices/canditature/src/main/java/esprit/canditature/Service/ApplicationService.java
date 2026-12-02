package esprit.canditature.Service;
import esprit.canditature.dto.*;
import esprit.canditature.entity.Application;
import esprit.canditature.feignClient.*;
import esprit.canditature.repository.ApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.LocalDate;
import java.util.List;
@Service
public class ApplicationService {
 private final ApplicationRepository repository;
 private final CandidatClient candidatClient;
 private final JobClient jobClient;
 public ApplicationService(ApplicationRepository repository,CandidatClient candidatClient,JobClient jobClient){this.repository=repository;this.candidatClient=candidatClient;this.jobClient=jobClient;}
 public Candidate getCandidat(Long id){return candidatClient.findById(id);}
 public JobResponse getJob(Long id){return jobClient.findById(id);}
 public List<Application> list(Long candidateId,Long jobId){return repository.search(candidateId,jobId);}
 private Application find(Long id){return repository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Candidature introuvable"));}
 public CandidatureResponse detail(Long id){Application a=find(id);return new CandidatureResponse(a.getId(),a.getCandidateId(),a.getJobId(),a.getMotivation(),a.getApplicationDate(),getCandidat(a.getCandidateId()),getJob(a.getJobId()));}
 public Application create(CandidatureRequest r){
  Candidate c=getCandidat(r.candidateId());
  JobResponse j=getJob(r.jobId());
  if(c==null || c.id()==null || j==null || j.id()==null || j.available()==null) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Reponse distante incomplete");
  if(!j.available()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Offre indisponible");
  if(repository.existsByCandidateIdAndJobId(r.candidateId(),r.jobId())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Candidature deja existante");
  LocalDate date=r.applicationDate()==null?LocalDate.now():r.applicationDate();
  checkDate(date); checkMotivation(r.motivation());
  return repository.saveAndFlush(new Application(r.candidateId(),r.jobId(),r.motivation(),date));
 }
 private void checkDate(LocalDate date){if(date.isAfter(LocalDate.now())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Date future interdite");}
 private void checkMotivation(String m){if(m==null || m.isBlank() || m.length()>4000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Motivation obligatoire (4000 caracteres maximum)");}
 public Application update(Long id,UpdateRequest r){Application a=find(id);if(r.motivation()!=null){checkMotivation(r.motivation());a.setMotivation(r.motivation());}if(r.applicationDate()!=null){checkDate(r.applicationDate());a.setApplicationDate(r.applicationDate());}return repository.save(a);}
 public void delete(Long id){repository.delete(find(id));}
}
