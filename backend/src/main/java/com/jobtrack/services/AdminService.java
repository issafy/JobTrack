package com.jobtrack.services;

import com.jobtrack.dto.EtudiantDetailResponse;
import com.jobtrack.dto.EtudiantResponse;
import com.jobtrack.dto.PageResponse;
import com.jobtrack.dto.StatistiquesGlobalesResponse;
import com.jobtrack.exceptions.RessourceIntrouvableException;
import com.jobtrack.models.Role;
import com.jobtrack.models.Statut;
import com.jobtrack.models.Utilisateur;
import com.jobtrack.repositories.CandidatureRepository;
import com.jobtrack.repositories.DocumentRepository;
import com.jobtrack.repositories.EntrepriseRepository;
import com.jobtrack.repositories.EntretienRepository;
import com.jobtrack.repositories.UtilisateurRepository;
import java.util.EnumMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consultation réservée au super admin (lecture seule) : étudiants et chiffres de la plateforme. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

    private final UtilisateurRepository utilisateurs;
    private final CandidatureRepository candidatures;
    private final EntrepriseRepository entreprises;
    private final DocumentRepository documents;
    private final EntretienRepository entretiens;
    private final StatistiquesService statistiques;

    public PageResponse<EtudiantResponse> listerEtudiants(String q, Pageable pageable) {
        String recherche = q == null || q.isBlank() ? null : q.trim();
        return PageResponse.de(utilisateurs.rechercherEtudiants(recherche, pageable));
    }

    /** 404 aussi pour un id de super admin : seuls les étudiants ont une fiche. */
    public EtudiantDetailResponse etudiant(Long id) {
        Utilisateur u = utilisateurs.findByIdAndRole(id, Role.ETUDIANT)
                .orElseThrow(() -> new RessourceIntrouvableException("Étudiant introuvable."));
        return new EtudiantDetailResponse(
                u.getId(), u.getEmail(), u.getNom(), u.getPrenom(),
                entreprises.countByUtilisateurId(id),
                documents.countByUtilisateurId(id),
                statistiques.calculer(id));
    }

    public StatistiquesGlobalesResponse statistiquesGlobales() {
        long total = candidatures.count();
        Map<Statut, Long> parStatut = new EnumMap<>(Statut.class);
        for (Statut statut : Statut.values()) {
            parStatut.put(statut, candidatures.countByStatut(statut));
        }
        return new StatistiquesGlobalesResponse(
                utilisateurs.countByRole(Role.ETUDIANT),
                entreprises.count(),
                total,
                entretiens.count(),
                documents.count(),
                parStatut,
                StatistiquesService.pourcentage(entretiens.compterToutesCandidaturesAvecEntretien(), total),
                StatistiquesService.pourcentage(parStatut.get(Statut.ACCEPTE), total));
    }
}
