package projectflow.web;

import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * Transforme les exceptions en réponses JSON {"message": "..."} avec le bon code HTTP.
 * Les messages des règles métier (services de Mariem) arrivent ainsi tels quels dans la page.
 */
@RestControllerAdvice
public class ApiErreurs {

    private static ResponseEntity<Map<String, String>> reponse(HttpStatus code, String message) {
        return ResponseEntity.status(code).body(Map.of("message", message == null ? "Erreur." : message));
    }

    /** Règle métier non respectée (R1, R2, R3, champ invalide...). */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> regleMetier(IllegalArgumentException e) {
        return reponse(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(Erreurs.NonConnecte.class)
    public ResponseEntity<Map<String, String>> nonConnecte(Erreurs.NonConnecte e) {
        return reponse(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler(Erreurs.AccesRefuse.class)
    public ResponseEntity<Map<String, String>> accesRefuse(Erreurs.AccesRefuse e) {
        return reponse(HttpStatus.FORBIDDEN, e.getMessage());
    }

    @ExceptionHandler(Erreurs.Introuvable.class)
    public ResponseEntity<Map<String, String>> introuvable(Erreurs.Introuvable e) {
        return reponse(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /** Contraintes de la base (CHECK, clé étrangère, UNIQUE...) : dernière barrière. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> contrainte(DataIntegrityViolationException e) {
        return reponse(HttpStatus.BAD_REQUEST, "Opération refusée par la base de données (contrainte non respectée).");
    }

    /** Corps de requête illisible (JSON mal formé, date invalide...). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> illisible(HttpMessageNotReadableException e) {
        return reponse(HttpStatus.BAD_REQUEST, "Données envoyées invalides (vérifiez les champs et les dates).");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> fichierTropGros(MaxUploadSizeExceededException e) {
        return reponse(HttpStatus.BAD_REQUEST, "Fichier trop volumineux (20 Mo maximum).");
    }
}
