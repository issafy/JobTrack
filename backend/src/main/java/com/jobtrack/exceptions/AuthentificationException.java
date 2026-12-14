package com.jobtrack.exceptions;

/** Keycloak a refusé l'échange (code expiré, refreshToken invalide…) → 401. */
public class AuthentificationException extends RuntimeException {

    public AuthentificationException(String message) {
        super(message);
    }
}
