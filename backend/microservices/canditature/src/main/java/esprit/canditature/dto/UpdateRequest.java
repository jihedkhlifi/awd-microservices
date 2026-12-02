package esprit.canditature.dto;
import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;
public record UpdateRequest(String motivation, @PastOrPresent LocalDate applicationDate) {}
