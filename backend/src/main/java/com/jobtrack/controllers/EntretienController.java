package com.jobtrack.controllers;

import com.jobtrack.dto.EntretienRequest;
import com.jobtrack.dto.EntretienResponse;
import com.jobtrack.services.EntretienService;
import com.jobtrack.services.UtilisateurCourantService;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/entretiens")
@RequiredArgsConstructor
public class EntretienController {

    private final EntretienService entretiens;
    private final UtilisateurCourantService utilisateurs;

    /**
     * Calendrier : GET /api/entretiens?debut=2026-12-01T00:00:00&fin=2027-01-01T00:00:00
     * Fiche candidature : GET /api/entretiens?candidatureId=5
     */
    @PreAuthorize("hasRole('ETUDIANT')")
    @GetMapping
    public List<EntretienResponse> lister(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "candidatureId", required = false) Long candidatureId,
            @RequestParam(name = "debut", required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
            @RequestParam(name = "fin", required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
        return entretiens.lister(idUtilisateur(jwt), candidatureId, debut, fin);
    }

    @PreAuthorize("hasRole('ETUDIANT')")
    @GetMapping("/{id}")
    public EntretienResponse trouver(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        return entretiens.trouver(idUtilisateur(jwt), id);
    }

    /** Une candidature ENVOYE passe automatiquement à ENTRETIEN. */
    @PreAuthorize("hasRole('ETUDIANT')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EntretienResponse creer(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody EntretienRequest demande) {
        return entretiens.creer(idUtilisateur(jwt), demande);
    }

    @PreAuthorize("hasRole('ETUDIANT')")
    @PutMapping("/{id}")
    public EntretienResponse modifier(
            @AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id, @Valid @RequestBody EntretienRequest demande) {
        return entretiens.modifier(idUtilisateur(jwt), id, demande);
    }

    @PreAuthorize("hasRole('ETUDIANT')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        entretiens.supprimer(idUtilisateur(jwt), id);
    }

    private Long idUtilisateur(Jwt jwt) {
        return utilisateurs.depuis(jwt).getId();
    }
}
