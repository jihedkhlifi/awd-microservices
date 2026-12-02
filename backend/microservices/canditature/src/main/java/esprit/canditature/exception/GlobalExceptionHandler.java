package esprit.canditature.exception;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Candidat ou job introuvable => 404
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Map<String, String>> handleNotFound(FeignException e) {
        return build(HttpStatus.NOT_FOUND, "Candidat ou job introuvable");
    }

    // Service arrêté ou absent d'Eureka => 503
    @ExceptionHandler(RetryableException.class)
    public ResponseEntity<Map<String, String>> handleUnavailable(RetryableException e) {
        return build(HttpStatus.SERVICE_UNAVAILABLE, "Service distant indisponible");
    }

    // Réponse JSON illisible pour le DTO => 502
    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<Map<String, String>> handleDecode(DecodeException e) {
        return build(HttpStatus.BAD_GATEWAY, "Réponse du service distant illisible");
    }

    // Toute autre erreur Feign (par exemple 503 renvoyé par le LoadBalancer) => 503
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, String>> handleFeign(FeignException e) {
        return build(HttpStatus.SERVICE_UNAVAILABLE, "Erreur de communication avec le service distant");
    }

    private ResponseEntity<Map<String, String>> build(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}