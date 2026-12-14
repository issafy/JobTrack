package com.jobtrack.exceptions;

/**
 * Ressource absente OU appartenant à un autre utilisateur → 404.
 * Les deux cas ne sont pas distingués, pour ne pas révéler l'existence des données d'autrui.
 */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
