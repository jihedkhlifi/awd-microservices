package esprit.canditature.repository;
import esprit.canditature.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
public interface ApplicationRepository extends JpaRepository<Application,Long> {
 boolean existsByCandidateIdAndJobId(Long candidateId,Long jobId);
 @Query("select a from Application a where (:candidateId is null or a.candidateId = :candidateId) and (:jobId is null or a.jobId = :jobId) order by a.id desc")
 List<Application> search(@Param("candidateId") Long candidateId,@Param("jobId") Long jobId);
}
