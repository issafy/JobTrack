package com.jobtrack.models;

/**
 * Rôle applicatif, stocké en base (colonne utilisateur.role).
 * Keycloak gère l'identité (connexion, mot de passe) ; l'API décide des droits.
 */
public enum Role {
    /** Gère ses propres candidatures, entreprises, documents et entretiens. */
    ETUDIANT,
    /** Consulte les étudiants et les statistiques globales (lecture seule). */
    SUPER_ADMIN
}
