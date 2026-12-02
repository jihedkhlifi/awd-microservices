package esprit.canditature.repository;

import esprit.canditature.entity.Candidature;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CandidatureRepository extends JpaRepository<Candidature, Long> {
    boolean existsByCandidateIdAndJobId(Long candidateId, Long jobId);
    List<Candidature> findByCandidateId(Long candidateId);
    List<Candidature> findByJobId(Long jobId);
    List<Candidature> findByCandidateIdAndJobId(Long candidateId, Long jobId);
}