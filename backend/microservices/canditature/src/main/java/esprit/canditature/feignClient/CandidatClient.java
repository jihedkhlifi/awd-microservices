package esprit.canditature.feignClient;

import esprit.canditature.dto.Candidate;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client déclaratif vers le microservice candidat.
 * name = nom logique dans Eureka : aucune URL ni aucun port écrits en dur.
 */
@FeignClient(name = "CANDIDAT")
public interface CandidatClient {

    // chemin exact du contrôleur de candidat, préfixe /mic1 compris
    @GetMapping("/mic1/candidates/{id}")
    Candidate findById(@PathVariable("id") Long id);
}
