package com.jobtrack.dto;

import com.jobtrack.models.Document;
import com.jobtrack.models.TypeDocument;
import java.time.LocalDate;

/**
 * Ce que l'API renvoie. « cheminFichier » (nom attendu par le frontend) contient l'URL de
 * téléchargement de l'API, jamais le vrai chemin sur le serveur.
 */
public record DocumentResponse(
        Long id,
        String nom,
        TypeDocument type,
        String cheminFichier,
        LocalDate dateAjout,
        long taille) {

    /** N'utilise pas l'utilisateur (relation LAZY) : sûre hors transaction. */
    public static DocumentResponse de(Document d) {
        return new DocumentResponse(
                d.getId(), d.getNom(), d.getType(), "/api/documents/" + d.getId() + "/fichier",
                d.getDateAjout(), d.getTaille());
    }
}
