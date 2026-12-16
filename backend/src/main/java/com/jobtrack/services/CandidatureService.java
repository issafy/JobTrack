package com.jobtrack.services;

import com.jobtrack.dto.CandidatureDetailResponse;
import com.jobtrack.dto.CandidatureRequest;
import com.jobtrack.dto.CandidatureResponse;
import com.jobtrack.dto.PageResponse;
import com.jobtrack.exceptions.RegleMetierException;
import com.jobtrack.exceptions.RessourceIntrouvableException;
import com.jobtrack.models.Candidature;
import com.jobtrack.models.Document;
import com.jobtrack.models.HistoriqueStatut;
import com.jobtrack.models.Statut;
import com.jobtrack.models.TypeDocument;
import com.jobtrack.models.Utilisateur;
import com.jobtrack.repositories.CandidatureRepository;
import com.jobtrack.repositories.DocumentRepository;
import com.jobtrack.repositories.UtilisateurRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CandidatureService {

    /** Relance : candidature « envoyée » sans réponse depuis 10 jours. */
    static final int JOURS_AVANT_RELANCE = 10;

    private final CandidatureRepository candidatures;
    private final DocumentRepository documents;
    private final UtilisateurRepository utilisateurs;
    private final EntrepriseService entreprises;
    private final EnvoiCandidatureService envoi;

    @Transactional(readOnly = true)
    public PageResponse<CandidatureResponse> lister(
            Long utilisateurId, Statut statut, Long entrepriseId, String q, Pageable pageable) {
        String recherche = (q == null || q.isBlank()) ? null : q.trim();
        return PageResponse.de(candidatures.rechercher(utilisateurId, statut, entrepriseId, recherche, pageable)
                .map(CandidatureResponse::de));
    }

    @Transactional(readOnly = true)
    public CandidatureDetailResponse trouver(Long utilisateurId, Long id) {
        return CandidatureDetailResponse.de(charger(utilisateurId, id));
    }

    @Transactional(readOnly = true)
    public List<CandidatureResponse> relances(Long utilisateurId) {
        LocalDate limite = LocalDate.now().minusDays(JOURS_AVANT_RELANCE);
        return candidatures.findByUtilisateurIdAndStatutAndDateEnvoiLessThanEqual(utilisateurId, Statut.ENVOYE, limite)
                .stream().map(CandidatureResponse::de).toList();
    }

    /** Règle : une nouvelle candidature a le statut ENVOYE (première ligne d'historique, ancienStatut = null). */
    @Transactional
    /**
     * Nouvelle candidature, au statut ENVOYE. Si l'envoi par e-mail est demandé (case du formulaire,
     * sinon préférence envoiAutomatique), elle est envoyée à l'entreprise et le résultat est noté.
     */
    public CandidatureDetailResponse creer(Long utilisateurId, CandidatureRequest demande) {
        Utilisateur utilisateur = utilisateurs.getReferenceById(utilisateurId);
        Candidature c = new Candidature();
        c.setUtilisateur(utilisateur);
        appliquer(utilisateurId, c, demande);
        c.setStatut(Statut.ENVOYE);
        ajouterHistorique(c, null, Statut.ENVOYE);
        candidatures.save(c);

        boolean envoyer = demande.envoyerParEmail() != null ? demande.envoyerParEmail() : utilisateur.isEnvoiAutomatique();
        if (envoyer) {
            envoi.envoyer(c);
        }
        return CandidatureDetailResponse.de(c);
    }

    @Transactional
    public CandidatureDetailResponse modifier(Long utilisateurId, Long id, CandidatureRequest demande) {
        Candidature c = charger(utilisateurId, id);
        appliquer(utilisateurId, c, demande);
        return CandidatureDetailResponse.de(c);
    }

    /** Supprime aussi ses entretiens et son historique (cascade). */
    @Transactional
    public void supprimer(Long utilisateurId, Long id) {
        candidatures.delete(charger(utilisateurId, id));
    }

    @Transactional
    public CandidatureDetailResponse changerStatut(Long utilisateurId, Long id, Statut nouveau) {
        Candidature c = charger(utilisateurId, id);
        changerStatut(c, nouveau);
        return CandidatureDetailResponse.de(c);
    }

    /**
     * SEUL point qui modifie le statut d'une candidature : vérifie la transition et écrit l'historique.
     * Transitions : ENVOYE → ENTRETIEN, ACCEPTE, REFUSE ; ENTRETIEN → ACCEPTE, REFUSE.
     */
    void changerStatut(Candidature c, Statut nouveau) {
        Statut ancien = c.getStatut();
        if (!ancien.peutPasserA(nouveau)) {
            throw new RegleMetierException(
                    "Changement de statut impossible : " + ancien + " → " + nouveau + ".");
        }
        c.setStatut(nouveau);
        ajouterHistorique(c, ancien, nouveau);
    }

    /** Utilisé aussi par EntretienService. */
    Candidature charger(Long utilisateurId, Long id) {
        return candidatures.findByIdAndUtilisateurId(id, utilisateurId)
                .orElseThrow(() -> new RessourceIntrouvableException("Candidature introuvable."));
    }

    private void appliquer(Long utilisateurId, Candidature c, CandidatureRequest d) {
        c.setPoste(d.poste().trim());
        c.setType(d.type());
        c.setDateEnvoi(d.dateEnvoi());
        c.setSource(d.source());
        c.setNotes(d.notes());
        c.setEntreprise(entreprises.charger(utilisateurId, d.entrepriseId()));
        c.setCv(document(utilisateurId, d.cvId(), TypeDocument.CV));
        c.setLettre(document(utilisateurId, d.lettreId(), TypeDocument.LETTRE));
    }

    /** Le document doit appartenir à l'utilisateur et être du bon type (un CV dans « cv »…). */
    private Document document(Long utilisateurId, Long id, TypeDocument attendu) {
        if (id == null) {
            return null;
        }
        Document d = documents.findByIdAndUtilisateurId(id, utilisateurId)
                .orElseThrow(() -> new RessourceIntrouvableException("Document introuvable."));
        if (d.getType() != attendu) {
            throw new RegleMetierException(attendu == TypeDocument.CV
                    ? "Le document choisi comme CV n'est pas un CV."
                    : "Le document choisi comme lettre n'est pas une lettre.");
        }
        return d;
    }

    private static void ajouterHistorique(Candidature c, Statut ancien, Statut nouveau) {
        HistoriqueStatut h = new HistoriqueStatut();
        h.setCandidature(c);
        h.setAncienStatut(ancien);
        h.setNouveauStatut(nouveau);
        h.setDate(LocalDateTime.now());
        c.getHistorique().add(0, h);
    }
}
