package com.jobtrack.exceptions;

/** Règle de gestion violée (transition de statut interdite, entreprise encore utilisée…) → 409. */
public class RegleMetierException extends RuntimeException {

    public RegleMetierException(String message) {
        super(message);
    }
}
