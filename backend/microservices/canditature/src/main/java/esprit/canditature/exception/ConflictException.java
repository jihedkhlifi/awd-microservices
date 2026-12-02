package esprit.canditature.exception;

/** 409 : la demande contredit l'état actuel (job fermé, double candidature). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) { super(message); }
}
