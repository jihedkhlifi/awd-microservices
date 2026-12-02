package esprit.canditature.dto;
public record JobResponse(Long id, String name, String description, Boolean available, java.time.LocalDate date, CategoryResponse category) {}
