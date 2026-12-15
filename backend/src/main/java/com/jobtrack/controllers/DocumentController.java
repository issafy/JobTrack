package com.jobtrack.controllers;

import com.jobtrack.dto.DocumentResponse;
import com.jobtrack.models.TypeDocument;
import com.jobtrack.services.DocumentService;
import com.jobtrack.services.DocumentService.Telechargement;
import com.jobtrack.services.UtilisateurCourantService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documents;
    private final UtilisateurCourantService utilisateurs;

    /** GET /api/documents ou /api/documents?type=CV */
    @PreAuthorize("hasRole('ETUDIANT')")
    @GetMapping
    public List<DocumentResponse> lister(
            @AuthenticationPrincipal Jwt jwt, @RequestParam(name = "type", required = false) TypeDocument type) {
        return documents.lister(idUtilisateur(jwt), type);
    }

    @PreAuthorize("hasRole('ETUDIANT')")
    @GetMapping("/{id}")
    public DocumentResponse trouver(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        return documents.trouver(idUtilisateur(jwt), id);
    }

    /**
     * POST /api/documents en « multipart/form-data » avec :
     * fichier (le PDF), type (CV ou LETTRE), nom (facultatif).
     */
    @PreAuthorize("hasRole('ETUDIANT')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse ajouter(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("fichier") MultipartFile fichier,
            @RequestParam("type") TypeDocument type,
            @RequestParam(name = "nom", required = false) String nom) {
        return documents.ajouter(idUtilisateur(jwt), fichier, type, nom);
    }

    /** Le navigateur doit appeler cette URL avec l'en-tête Authorization (pas un simple lien). */
    @PreAuthorize("hasRole('ETUDIANT')")
    @GetMapping("/{id}/fichier")
    public ResponseEntity<Resource> telecharger(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        Telechargement t = documents.telecharger(idUtilisateur(jwt), id);
        ContentDisposition disposition =
                ContentDisposition.inline().filename(t.nom() + ".pdf", StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(t.fichier());
    }

    @PreAuthorize("hasRole('ETUDIANT')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        documents.supprimer(idUtilisateur(jwt), id);
    }

    private Long idUtilisateur(Jwt jwt) {
        return utilisateurs.depuis(jwt).getId();
    }
}
