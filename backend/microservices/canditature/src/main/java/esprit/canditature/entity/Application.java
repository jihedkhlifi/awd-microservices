package esprit.canditature.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

/**
 * Une candidature relie un candidat et un job qui vivent dans d'autres bases :
 * on ne stocke que leurs identifiants (pas de @ManyToOne, pas de clé étrangère).
 */
@Entity
@Table(name = "application",
        uniqueConstraints = @UniqueConstraint(name = "uk_application_candidate_job",
                columnNames = {"candidate_id", "job_id"}))
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "candidate_id", nullable = false)
    private Long candidateId;   // identifiant d'un candidat de CANDIDAT

    @Column(name = "job_id", nullable = false)
    private Long jobId;         // identifiant d'un job de JOB

    @Column(nullable = false, length = 2000)
    private String motivation;

    private LocalDate applicationDate;

    protected Application() {
    }

    public Application(Long candidateId, Long jobId, String motivation, LocalDate applicationDate) {
        this.candidateId = candidateId;
        this.jobId = jobId;
        this.motivation = motivation;
        this.applicationDate = applicationDate;
    }

    public Long getId() { return id; }
    public Long getCandidateId() { return candidateId; }
    public Long getJobId() { return jobId; }
    public String getMotivation() { return motivation; }
    public void setMotivation(String motivation) { this.motivation = motivation; }
    public LocalDate getApplicationDate() { return applicationDate; }
    public void setApplicationDate(LocalDate applicationDate) { this.applicationDate = applicationDate; }
}
