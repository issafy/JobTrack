package com.jobtrack.exceptions;

/** Le serveur de messagerie a refusé ou n'a pas pu envoyer un e-mail demandé explicitement → 502. */
public class EnvoiImpossibleException extends RuntimeException {

    public EnvoiImpossibleException(String message) {
        super(message);
    }
}
