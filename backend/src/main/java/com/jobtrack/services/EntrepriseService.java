package com.jobtrack.services;

import com.jobtrack.dto.EntrepriseRequest;
import com.jobtrack.dto.EntrepriseResponse;
import com.jobtrack.dto.PageResponse;
import com.jobtrack.exceptions.RegleMetierException;
import com.jobtrack.exceptions.RessourceIntrouvableException;
import com.jobtrack.models.Entreprise;
import com.jobtrack.repositories.CandidatureRepository;
import com.jobtrack.repositories.EntrepriseRepository;
import com.jobtrack.repositories.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EntrepriseService {

    private final EntrepriseRepository entreprises;
    private final CandidatureRepository candidatures;
    private final UtilisateurRepository utilisateurs;

    @Transactional(readOnly = true)
    public PageResponse<EntrepriseResponse> lister(Long utilisateurId, String q, Pageable pageable) {
        String recherche = (q == null || q.isBlank()) ? null : q.trim();
        return PageResponse.de(entreprises.rechercher(utilisateurId, recherche, pageable).map(EntrepriseResponse::de));
    }

    @Transactional(readOnly = true)
    public EntrepriseResponse trouver(Long utilisateurId, Long id) {
        return EntrepriseResponse.de(charger(utilisateurId, id));
    }

    @Transactional
    public EntrepriseResponse creer(Long utilisateurId, EntrepriseRequest demande) {
        Entreprise e = new Entreprise();
        appliquer(e, demande);
        e.setUtilisateur(utilisateurs.getReferenceById(utilisateurId));
        return EntrepriseResponse.de(entreprises.save(e));
    }

    @Transactional
    public EntrepriseResponse modifier(Long utilisateurId, Long id, EntrepriseRequest demande) {
        Entreprise e = charger(utilisateurId, id);
        appliquer(e, demande);
        return EntrepriseResponse.de(e);
    }

    /** Règle : une entreprise liée à des candidatures ne peut pas être supprimée. */
    @Transactional
    public void supprimer(Long utilisateurId, Long id) {
        Entreprise e = charger(utilisateurId, id);
        if (candidatures.existsByEntrepriseId(id)) {
            throw new RegleMetierException(
                    "Cette entreprise est liée à des candidatures : supprimez-les d'abord.");
        }
        entreprises.delete(e);
    }

    /** Utilisé aussi par CandidatureService pour vérifier que l'entreprise appartient à l'utilisateur. */
    Entreprise charger(Long utilisateurId, Long id) {
        return entreprises.findByIdAndUtilisateurId(id, utilisateurId)
                .orElseThrow(() -> new RessourceIntrouvableException("Entreprise introuvable."));
    }

    private static void appliquer(Entreprise e, EntrepriseRequest d) {
        e.setNom(d.nom().trim());
        e.setSecteur(d.secteur());
        e.setVille(d.ville());
        e.setSiteWeb(d.siteWeb());
        e.setContactNom(d.contactNom());
        e.setContactEmail(d.contactEmail());
        e.setContactTel(d.contactTel());
    }
}
