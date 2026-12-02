package esprit.canditature.exception;

/** 404 : la ressource (locale ou distante) n'existe pas. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) { super(message); }
}
