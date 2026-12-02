package esprit.canditature.dto;
public record CandidatureResponse(Long id, Long candidateId, Long jobId, String motivation, java.time.LocalDate applicationDate, Candidate candidate, JobResponse job) {}
