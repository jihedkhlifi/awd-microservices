package esprit.canditature;

import esprit.canditature.dto.Address;
import esprit.canditature.dto.Candidate;
import esprit.canditature.dto.JobDto;
import esprit.canditature.feignClient.CandidatClient;
import esprit.canditature.feignClient.JobClient;
import esprit.canditature.repository.ApplicationRepository;
import feign.FeignException;
import feign.Request;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Règles métier et traduction des erreurs distantes, sans Eureka :
 * CandidatClient et JobClient sont remplacés par des mocks.
 */
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class ApplicationApiTest {

    private static final String URL = "/mic3/candidature/applications";

    @Autowired MockMvc mvc;
    @Autowired ApplicationRepository repository;
    @MockBean CandidatClient candidatClient;
    @MockBean JobClient jobClient;

    private final Candidate badia = new Candidate(1L, "Badia", "Abouhdid", "badia@example.com",
            new Address(1L, "Avenue Habib Bourguiba", "12B", "1001", 1L));
    private final JobDto openJob = new JobDto(3L, "Data Analyst", "SQL", true, LocalDate.of(2026, 8, 20));
    private final JobDto closedJob = new JobDto(4L, "Data Engineer", "Pipelines", false, LocalDate.of(2026, 7, 15));

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        when(candidatClient.findById(1L)).thenReturn(badia);
        when(jobClient.findById(3L)).thenReturn(openJob);
        when(jobClient.findById(4L)).thenReturn(closedJob);
    }

    private static String body(long candidateId, long jobId, String extra) {
        return "{\"candidateId\":" + candidateId + ",\"jobId\":" + jobId
                + ",\"motivation\":\"Profil Java / Spring\"" + extra + "}";
    }

    private static Request req(String url) {
        return Request.create(Request.HttpMethod.GET, url, Map.of(), null, StandardCharsets.UTF_8, null);
    }

    private static FeignException.NotFound notFound(String url) {
        return new FeignException.NotFound("404", req(url), null, Map.of());
    }

    private org.springframework.test.web.servlet.ResultActions postuler(String json) throws Exception {
        return mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void test1_postulerAvecCandidatEtJobExistants_201() throws Exception {
        postuler(body(1, 3, "")).andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.candidateId").value(1))
                .andExpect(jsonPath("$.jobId").value(3))
                .andExpect(jsonPath("$.applicationDate").value(LocalDate.now().toString()));
    }

    @Test
    void test2_postulerDeuxFoisAuMemeJob_409() throws Exception {
        postuler(body(1, 3, "")).andExpect(status().isCreated());
        postuler(body(1, 3, "")).andExpect(status().isConflict());
    }

    @Test
    void test3_jobFerme_409() throws Exception {
        postuler(body(1, 4, "")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Le job 4 n'est plus disponible"));
    }

    @Test
    void test4_candidatInexistant_404_etJobNonContacte() throws Exception {
        when(candidatClient.findById(99L)).thenThrow(notFound("http://CANDIDAT/mic1/candidates/99"));
        postuler(body(99, 3, "")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Candidat 99 introuvable"));
        verify(jobClient, never()).findById(anyLong());
    }

    @Test
    void jobInexistant_404() throws Exception {
        when(jobClient.findById(42L)).thenThrow(notFound("http://JOB/api/jobs/42"));
        postuler(body(1, 42, "")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Job 42 introuvable"));
    }

    @Test
    void regle5_dateFuture_400_sansAppelReseau() throws Exception {
        postuler(body(1, 3, ",\"applicationDate\":\"" + LocalDate.now().plusDays(1) + "\""))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(candidatClient, jobClient);
    }

    @Test
    void motivationManquante_400() throws Exception {
        postuler("{\"candidateId\":1,\"jobId\":3}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.motivation").exists());
    }

    @Test
    void test5_candidatArrete_503() throws Exception {
        // connexion refusée : Feign lève une RetryableException (mockée pour ne pas dépendre de la version de Feign)
        when(candidatClient.findById(1L)).thenThrow(mock(RetryableException.class));
        postuler(body(1, 3, "")).andExpect(status().isServiceUnavailable());
    }

    @Test
    void candidatAbsentDEureka_503() throws Exception {
        when(candidatClient.findById(1L)).thenThrow(new FeignException.ServiceUnavailable(
                "Load balancer does not contain an instance for the service CANDIDAT",
                req("http://CANDIDAT/mic1/candidates/1"), null, Map.of()));
        postuler(body(1, 3, "")).andExpect(status().isServiceUnavailable());
    }

    @Test
    void jsonIllisible_502() throws Exception {
        when(jobClient.findById(3L)).thenThrow(new DecodeException(200, "bad json", req("http://JOB/api/jobs/3")));
        postuler(body(1, 3, "")).andExpect(status().isBadGateway());
    }

    @Test
    void detailEnrichi_listeFiltree_modification_suppression() throws Exception {
        String location = postuler(body(1, 3, "")).andReturn().getResponse().getHeader("Location");
        String id = location.substring(location.lastIndexOf('/') + 1);

        mvc.perform(get(URL + "/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.candidate.firstname").value("Badia"))
                .andExpect(jsonPath("$.candidate.address.street").value("Avenue Habib Bourguiba"))
                .andExpect(jsonPath("$.job.name").value("Data Analyst"))
                .andExpect(jsonPath("$.job.available").value(true));

        mvc.perform(get(URL).param("candidateId", "1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(URL).param("jobId", "999")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivation\":\"Nouvelle motivation\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.motivation").value("Nouvelle motivation"));
        mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationDate\":\"" + LocalDate.now().plusDays(3) + "\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(delete(URL + "/" + id)).andExpect(status().isNoContent());
        mvc.perform(get(URL + "/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void demo_getCandidat_viaFeign() throws Exception {
        mvc.perform(get("/mic3/candidature/candidat/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("badia@example.com"));
        when(candidatClient.findById(7L)).thenThrow(notFound("http://CANDIDAT/mic1/candidates/7"));
        mvc.perform(get("/mic3/candidature/candidat/7")).andExpect(status().isNotFound());
    }
}
