package com.jobtrack.dto;

import com.jobtrack.models.Role;
import com.jobtrack.models.Utilisateur;

/** Profil de l'utilisateur connecté. Nom, prénom et email se modifient dans Keycloak. */
public record UtilisateurResponse(Long id, String email, String nom, String prenom, Role role, boolean envoiAutomatique) {

    public static UtilisateurResponse de(Utilisateur u) {
        return new UtilisateurResponse(u.getId(), u.getEmail(), u.getNom(), u.getPrenom(), u.getRole(), u.isEnvoiAutomatique());
    }
}
