package com.jobtrack.exceptions;

import com.jobtrack.dto.ErreurApi;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Gestionnaire global : intercepte les exceptions lancées par les controllers et les services
 * et les transforme en réponses JSON de même forme, sans jamais exposer de détail technique
 * (pas de trace Java, pas de nom de classe).
 * Les erreurs de sécurité (401, 403) sont gérées par Spring Security, pas ici.
 */
@RestControllerAdvice
public class GestionnaireErreurs {

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<ErreurApi> introuvable(RessourceIntrouvableException ex) {
        return reponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /** URL qui n'existe pas (ex. faute de frappe dans /api/utilisateurs/moi). */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErreurApi> urlInconnue(NoResourceFoundException ex) {
        return reponse(HttpStatus.NOT_FOUND, "Ressource introuvable.");
    }

    /** E-mail demandé explicitement (relance) que le serveur SMTP n'a pas pu envoyer. */
    @ExceptionHandler(EnvoiImpossibleException.class)
    public ResponseEntity<ErreurApi> envoiImpossible(EnvoiImpossibleException ex) {
        return reponse(HttpStatus.BAD_GATEWAY, ex.getMessage());
    }

    @ExceptionHandler(RegleMetierException.class)
    public ResponseEntity<ErreurApi> regleMetier(RegleMetierException ex) {
        return reponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErreurApi> validation(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(erreur -> erreur.getField() + " : " + erreur.getDefaultMessage())
                .toList();
        ErreurApi corps = new ErreurApi(
                HttpStatus.BAD_REQUEST.value(), "Les données envoyées sont invalides.", details);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(corps);
    }

    /** JSON mal formé, date illisible, valeur d'énumération inconnue (ex. statut « FINI »). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErreurApi> corpsIllisible(HttpMessageNotReadableException ex) {
        return reponse(HttpStatus.BAD_REQUEST,
                "Le corps de la requête est illisible ou contient une valeur invalide.");
    }

    /** Paramètre d'URL du mauvais type (ex. ?statut=FINI ou /api/candidatures/abc). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErreurApi> parametreInvalide(MethodArgumentTypeMismatchException ex) {
        return reponse(HttpStatus.BAD_REQUEST, "Valeur invalide pour le paramètre « " + ex.getName() + " ».");
    }

    /** Fichier refusé par le service : vide, trop gros ou pas un PDF. */
    @ExceptionHandler(FichierInvalideException.class)
    public ResponseEntity<ErreurApi> fichierInvalide(FichierInvalideException ex) {
        return reponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /** Keycloak a refusé le refreshToken. */
    @ExceptionHandler(AuthentificationException.class)
    public ResponseEntity<ErreurApi> authentification(AuthentificationException ex) {
        return reponse(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    /** Paramètre de requête refusé (ex. tri sur un champ inconnu). */
    @ExceptionHandler(RequeteInvalideException.class)
    public ResponseEntity<ErreurApi> requeteInvalide(RequeteInvalideException ex) {
        return reponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /** Limite de taille de Spring (spring.servlet.multipart.max-file-size) dépassée. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErreurApi> fichierTropGros(MaxUploadSizeExceededException ex) {
        return reponse(HttpStatus.CONTENT_TOO_LARGE, "Le fichier dépasse la taille maximale de 5 Mo.");
    }

    /** Partie « fichier » ou paramètre obligatoire absent de la requête. */
    @ExceptionHandler({MissingServletRequestPartException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<ErreurApi> partieManquante(Exception ex) {
        return reponse(HttpStatus.BAD_REQUEST, "Requête incomplète : fichier ou paramètre obligatoire manquant.");
    }

    private ResponseEntity<ErreurApi> reponse(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(ErreurApi.de(statut.value(), message));
    }
}
