package com.jobtrack.controllers;

import com.jobtrack.dto.CandidatureDetailResponse;
import com.jobtrack.dto.CandidatureRequest;
import com.jobtrack.dto.CandidatureResponse;
import com.jobtrack.dto.PageResponse;
import com.jobtrack.dto.StatutRequest;
import com.jobtrack.models.Statut;
import com.jobtrack.services.CandidatureService;
import com.jobtrack.services.UtilisateurCourantService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/candidatures")
@RequiredArgsConstructor
public class CandidatureController {

    private static final Set<String> TRIS = Set.of("dateEnvoi", "poste", "statut", "type", "entreprise.nom");

    private final CandidatureService candidatures;
    private final UtilisateurCourantService utilisateurs;

    /** GET /api/candidatures?statut=ENVOYE&entrepriseId=3&q=java&page=0&size=20 (filtres facultatifs) */
    @PreAuthorize("hasRole('ETUDIANT')")
    @GetMapping
    public PageResponse<CandidatureResponse> lister(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "statut", required = false) Statut statut,
            @RequestParam(name = "entrepriseId", required = false) Long entrepriseId,
            @RequestParam(name = "q", required = false) String q,
            @PageableDefault(size = 20, sort = "dateEnvoi", direction = Sort.Direction.DESC) Pageable pageable) {
        return candidatures.lister(idUtilisateur(jwt), statut, entrepriseId, q, Tri.verifier(pageable, TRIS));
    }

    /** Candidatures ENVOYE sans réponse depuis 10 jours ou plus. */
    @PreAuthorize("hasRole('ETUDIANT')")
    @GetMapping("/relances")
    public List<CandidatureResponse> relances(@AuthenticationPrincipal Jwt jwt) {
        return candidatures.relances(idUtilisateur(jwt));
    }

    @PreAuthorize("hasRole('ETUDIANT')")
    @GetMapping("/{id}")
    public CandidatureDetailResponse trouver(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        return candidatures.trouver(idUtilisateur(jwt), id);
    }

    @PreAuthorize("hasRole('ETUDIANT')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CandidatureDetailResponse creer(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CandidatureRequest demande) {
        return candidatures.creer(idUtilisateur(jwt), demande);
    }

    /** Modifie les champs ; le statut se change uniquement avec PATCH /statut. */
    @PreAuthorize("hasRole('ETUDIANT')")
    @PutMapping("/{id}")
    public CandidatureDetailResponse modifier(
            @AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id, @Valid @RequestBody CandidatureRequest demande) {
        return candidatures.modifier(idUtilisateur(jwt), id, demande);
    }

    /** Corps : { "statut": "ACCEPTE" }. 409 si la transition est interdite. */
    @PreAuthorize("hasRole('ETUDIANT')")
    @PatchMapping("/{id}/statut")
    public CandidatureDetailResponse changerStatut(
            @AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id, @Valid @RequestBody StatutRequest demande) {
        return candidatures.changerStatut(idUtilisateur(jwt), id, demande.statut());
    }

    /**
     * Relance par e-mail au contact de l'entreprise (CV et lettre joints à nouveau) ; le délai de 10 jours
     * repart de la relance. 409 : pas au statut « Envoyé », trop tôt ou pas d'adresse ; 502 : envoi en échec.
     */
    @PreAuthorize("hasRole('ETUDIANT')")
    @PostMapping("/{id}/relance")
    public CandidatureDetailResponse relancer(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        return candidatures.relancer(idUtilisateur(jwt), id);
    }

    @PreAuthorize("hasRole('ETUDIANT')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        candidatures.supprimer(idUtilisateur(jwt), id);
    }

    private Long idUtilisateur(Jwt jwt) {
        return utilisateurs.depuis(jwt).getId();
    }
}
