package esprit.canditature.dto;

/** Adresse imbriquée dans le JSON d'un candidat. */
public record Address(Long id, String street, String houseNumber, String zipCode, Long candidateId) {
}
