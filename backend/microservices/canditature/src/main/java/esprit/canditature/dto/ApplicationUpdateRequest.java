package esprit.canditature.dto;

import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

/** Corps de PUT /applications/{id} : seuls la motivation et la date sont modifiables. */
public record ApplicationUpdateRequest(
        @Pattern(regexp = ".*\\S.*", message = "motivation ne peut pas être vide") String motivation,
        LocalDate applicationDate
) {
}
