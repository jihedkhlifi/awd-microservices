package esprit.canditature.exception;
import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
@RestControllerAdvice
public class GlobalExceptionHandler {
 private ResponseEntity<Map<String,Object>> error(HttpStatusCode status,String message){return ResponseEntity.status(status).body(Map.of("status",status.value(),"message",message));}
 @ExceptionHandler(FeignException.NotFound.class) public ResponseEntity<?> notFound(FeignException.NotFound e){return error(HttpStatus.NOT_FOUND,"Candidat ou job introuvable");}
 @ExceptionHandler(RetryableException.class) public ResponseEntity<?> unavailable(RetryableException e){return error(HttpStatus.SERVICE_UNAVAILABLE,"Service distant indisponible");}
 @ExceptionHandler(DecodeException.class) public ResponseEntity<?> decode(DecodeException e){return error(HttpStatus.BAD_GATEWAY,"Reponse distante illisible");}
 @ExceptionHandler(FeignException.class) public ResponseEntity<?> feign(FeignException e){return error(e.status()==503 || e.status()==-1 ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.BAD_GATEWAY,"Erreur du service distant");}
 @ExceptionHandler(ResponseStatusException.class) public ResponseEntity<?> business(ResponseStatusException e){return error(e.getStatusCode(),e.getReason()==null?"Erreur":e.getReason());}
 @ExceptionHandler(DataIntegrityViolationException.class) public ResponseEntity<?> conflict(DataIntegrityViolationException e){return error(HttpStatus.CONFLICT,"Contrainte de donnees violee");}
 @ExceptionHandler(MethodArgumentNotValidException.class) public ResponseEntity<?> invalid(MethodArgumentNotValidException e){return error(HttpStatus.BAD_REQUEST,"Donnees invalides : "+e.getBindingResult().getFieldErrors().stream().map(x->x.getField()+" "+x.getDefaultMessage()).toList());}
}
