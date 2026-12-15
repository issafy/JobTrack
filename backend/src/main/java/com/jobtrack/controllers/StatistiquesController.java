package com.jobtrack.controllers;

import com.jobtrack.dto.StatistiquesResponse;
import com.jobtrack.services.StatistiquesService;
import com.jobtrack.services.UtilisateurCourantService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/statistiques")
@RequiredArgsConstructor
public class StatistiquesController {

    private final StatistiquesService statistiques;
    private final UtilisateurCourantService utilisateurs;

    /** GET /api/statistiques : chiffres du tableau de bord de l'utilisateur connecté. */
    @PreAuthorize("hasRole('ETUDIANT')")
    @GetMapping
    public StatistiquesResponse calculer(@AuthenticationPrincipal Jwt jwt) {
        return statistiques.calculer(utilisateurs.depuis(jwt).getId());
    }
}
