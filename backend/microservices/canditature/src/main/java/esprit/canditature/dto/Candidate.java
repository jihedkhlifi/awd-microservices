package esprit.canditature.dto;

/**
 * Vue de candidature sur un candidat renvoyé par CANDIDAT (GET /mic1/candidates/{id}).
 * Les noms des champs reprennent exactement les clés du JSON (firstname, pas firstName).
 */
public record Candidate(Long id, String firstname, String lastname, String email, Address address) {
}
