package esprit.canditature.exception;

import feign.FeignException;
import feign.codec.DecodeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Traduit chaque erreur en réponse HTTP claire (corps RFC 7807 "application/problem+json").
 *
 *  - 400 / 409 : décisions métier de candidature
 *  - 404 / 502 / 503 : ce qui s'est passé chez un autre service (CANDIDAT, JOB)
 *
 * Spring choisit le gestionnaire le plus spécifique : FeignException.NotFound et DecodeException
 * passent avant FeignException (qui couvre aussi RetryableException).
 */
@RestControllerAdvice
public class RemoteErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(RemoteErrorHandler.class);

    // ---------------------------------------------------------------- erreurs métier locales

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail notFound(ResourceNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Ressource introuvable", ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail conflict(ConflictException ex) {
        return problem(HttpStatus.CONFLICT, "Conflit", ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail integrity(DataIntegrityViolationException ex) {
        return problem(HttpStatus.CONFLICT, "Conflit", "La candidature viole une contrainte d'unicité");
    }

    @ExceptionHandler(BadRequestException.class)
    public ProblemDetail badRequest(BadRequestException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Requête invalide", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "Validation échouée", "Un ou plusieurs champs sont invalides");
        pd.setProperty("errors", errors);
        return pd;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail unreadable(HttpMessageNotReadableException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Requête mal formée", "Corps absent ou JSON invalide");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail typeMismatch(MethodArgumentTypeMismatchException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Paramètre invalide",
                "Le paramètre '" + ex.getName() + "' a une valeur invalide : " + ex.getValue());
    }

    // ---------------------------------------------------------------- erreurs distantes (Feign)

    /** Candidat ou job introuvable chez le service distant -> 404. */
    @ExceptionHandler(FeignException.NotFound.class)
    public ProblemDetail remoteNotFound(FeignException.NotFound ex) {
        return problem(HttpStatus.NOT_FOUND, "Ressource distante introuvable", describe(ex));
    }

    /** Le service a répondu, mais son JSON ne correspond pas au DTO -> 502. */
    @ExceptionHandler(DecodeException.class)
    public ProblemDetail badGateway(DecodeException ex) {
        log.warn("Réponse distante illisible : {}", ex.getMessage());
        return problem(HttpStatus.BAD_GATEWAY, "Réponse distante illisible",
                "Le service appelé a renvoyé une réponse inexploitable");
    }

    /**
     * Le plus général, en dernier : service arrêté (RetryableException : connexion refusée,
     * timeout), absent d'Eureka (le load balancer renvoie 503) ou en erreur -> 503.
     */
    @ExceptionHandler(FeignException.class)
    public ProblemDetail unavailable(FeignException ex) {
        log.warn("Appel distant en échec ({}) : {}", ex.getClass().getSimpleName(), ex.getMessage());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Service indisponible", describe(ex));
    }

    // ---------------------------------------------------------------- utilitaires

    private static String describe(FeignException ex) {
        String target = ex.request() != null ? ex.request().httpMethod() + " " + ex.request().url() : "appel distant";
        return target + " a échoué" + (ex.status() > 0 ? " (statut " + ex.status() + ")" : "");
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(title);
        return pd;
    }
}
