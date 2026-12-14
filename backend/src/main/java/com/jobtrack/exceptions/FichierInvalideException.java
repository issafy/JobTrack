package com.jobtrack.exceptions;

/** Le fichier envoyé est refusé (vide, trop gros, pas un PDF) -> réponse 400. */
public class FichierInvalideException extends RuntimeException {

    public FichierInvalideException(String message) {
        super(message);
    }
}
