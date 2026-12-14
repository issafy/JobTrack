package com.jobtrack.exceptions;

/** Paramètre de requête incorrect (ex. tri sur un champ inconnu) → 400. */
public class RequeteInvalideException extends RuntimeException {

    public RequeteInvalideException(String message) {
        super(message);
    }
}
