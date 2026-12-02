package esprit.canditature.exception;

/** 400 : la requête elle-même est invalide (date dans le futur). */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) { super(message); }
}
