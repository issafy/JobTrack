package com.jobtrack.controllers;

import com.jobtrack.dto.EtudiantDetailResponse;
import com.jobtrack.dto.EtudiantResponse;
import com.jobtrack.dto.PageResponse;
import com.jobtrack.dto.StatistiquesGlobalesResponse;
import com.jobtrack.services.AdminService;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints du super admin (lecture seule). Un étudiant reçoit 403. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private static final Set<String> TRIS = Set.of("nom", "prenom", "email");

    private final AdminService admin;

    /** GET /api/admin/etudiants?q=&page=0&size=20&sort=nom,asc : étudiants et leur nombre de candidatures. */
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @GetMapping("/etudiants")
    public PageResponse<EtudiantResponse> etudiants(
            @RequestParam(name = "q", required = false) String q,
            @PageableDefault(size = 20, sort = "nom", direction = Sort.Direction.ASC) Pageable pageable) {
        return admin.listerEtudiants(q, Tri.verifier(pageable, TRIS));
    }

    /** GET /api/admin/etudiants/{id} : profil, volumes et statistiques d'un étudiant. */
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @GetMapping("/etudiants/{id}")
    public EtudiantDetailResponse etudiant(@PathVariable("id") Long id) {
        return admin.etudiant(id);
    }

    /** GET /api/admin/statistiques : chiffres de toute la plateforme. */
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @GetMapping("/statistiques")
    public StatistiquesGlobalesResponse statistiques() {
        return admin.statistiquesGlobales();
    }
}
