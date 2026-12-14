package com.jobtrack.controllers;

import com.jobtrack.dto.EntrepriseRequest;
import com.jobtrack.dto.EntrepriseResponse;
import com.jobtrack.dto.PageResponse;
import com.jobtrack.services.EntrepriseService;
import com.jobtrack.services.UtilisateurCourantService;
import jakarta.validation.Valid;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/entreprises")
@RequiredArgsConstructor
public class EntrepriseController {

    private static final Set<String> TRIS = Set.of("nom", "secteur", "ville");

    private final EntrepriseService entreprises;
    private final UtilisateurCourantService utilisateurs;

    /** GET /api/entreprises?q=&page=0&size=20&sort=nom,asc */
    @GetMapping
    public PageResponse<EntrepriseResponse> lister(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "q", required = false) String q,
            @PageableDefault(size = 20, sort = "nom", direction = Sort.Direction.ASC) Pageable pageable) {
        return entreprises.lister(idUtilisateur(jwt), q, Tri.verifier(pageable, TRIS));
    }

    @GetMapping("/{id}")
    public EntrepriseResponse trouver(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        return entreprises.trouver(idUtilisateur(jwt), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EntrepriseResponse creer(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody EntrepriseRequest demande) {
        return entreprises.creer(idUtilisateur(jwt), demande);
    }

    @PutMapping("/{id}")
    public EntrepriseResponse modifier(
            @AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id, @Valid @RequestBody EntrepriseRequest demande) {
        return entreprises.modifier(idUtilisateur(jwt), id, demande);
    }

    /** 409 si l'entreprise est liée à des candidatures. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        entreprises.supprimer(idUtilisateur(jwt), id);
    }

    private Long idUtilisateur(Jwt jwt) {
        return utilisateurs.depuis(jwt).getId();
    }
}
