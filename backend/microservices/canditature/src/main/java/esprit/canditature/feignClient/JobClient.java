package esprit.canditature.feignClient;

import esprit.canditature.dto.JobDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Client déclaratif vers le microservice job, retrouvé par son nom Eureka. */
@FeignClient(name = "JOB")
public interface JobClient {

    @GetMapping("/api/jobs/{id}")
    JobDto findById(@PathVariable("id") Long id);
}
