package com.jobtrack.controllers;

import com.jobtrack.dto.PreferencesRequest;
import com.jobtrack.dto.UtilisateurResponse;
import jakarta.validation.Valid;
import com.jobtrack.services.UtilisateurCourantService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/utilisateurs")
@RequiredArgsConstructor
public class UtilisateurController {

    private final UtilisateurCourantService utilisateurs;

    /** GET /api/utilisateurs/moi : profil et rôle de l'utilisateur connecté (créé au premier appel). */
    @PreAuthorize("hasAnyRole('ETUDIANT', 'SUPER_ADMIN')")
    @GetMapping("/moi")
    public UtilisateurResponse moi(@AuthenticationPrincipal Jwt jwt) {
        return UtilisateurResponse.de(utilisateurs.depuis(jwt));
    }

    /** PATCH /api/utilisateurs/moi/preferences : { "envoiAutomatique": true } */
    @PreAuthorize("hasRole('ETUDIANT')")
    @PatchMapping("/moi/preferences")
    public UtilisateurResponse preferences(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PreferencesRequest demande) {
        return UtilisateurResponse.de(utilisateurs.changerPreferences(jwt, demande.envoiAutomatique()));
    }
}
