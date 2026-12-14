package com.jobtrack.dto;

import java.util.List;

/**
 * Forme unique de toutes les erreurs renvoyées par l'API.
 * « details » liste les champs invalides (erreurs de validation), vide sinon.
 */
public record ErreurApi(int status, String message, List<String> details) {

    public static ErreurApi de(int status, String message) {
        return new ErreurApi(status, message, List.of());
    }
}
