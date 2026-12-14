package com.jobtrack.services;

import com.jobtrack.dto.EntretienRequest;
import com.jobtrack.dto.EntretienResponse;
import com.jobtrack.exceptions.RessourceIntrouvableException;
import com.jobtrack.models.Candidature;
import com.jobtrack.models.Entretien;
import com.jobtrack.models.Statut;
import com.jobtrack.repositories.EntretienRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EntretienService {

    private final EntretienRepository entretiens;
    private final CandidatureService candidatures;

    @Transactional(readOnly = true)
    public List<EntretienResponse> lister(
            Long utilisateurId, Long candidatureId, LocalDateTime debut, LocalDateTime fin) {
        return entretiens.rechercher(utilisateurId, candidatureId, debut, fin).stream()
                .map(EntretienResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public EntretienResponse trouver(Long utilisateurId, Long id) {
        return EntretienResponse.de(charger(utilisateurId, id));
    }

    @Transactional
    public EntretienResponse creer(Long utilisateurId, EntretienRequest demande) {
        Entretien e = new Entretien();
        appliquer(utilisateurId, e, demande);
        return EntretienResponse.de(entretiens.save(e));
    }

    @Transactional
    public EntretienResponse modifier(Long utilisateurId, Long id, EntretienRequest demande) {
        Entretien e = charger(utilisateurId, id);
        appliquer(utilisateurId, e, demande);
        return EntretienResponse.de(e);
    }

    /** Le statut de la candidature ne revient pas en arrière. */
    @Transactional
    public void supprimer(Long utilisateurId, Long id) {
        entretiens.delete(charger(utilisateurId, id));
    }

    private Entretien charger(Long utilisateurId, Long id) {
        return entretiens.findByIdAndCandidatureUtilisateurId(id, utilisateurId)
                .orElseThrow(() -> new RessourceIntrouvableException("Entretien introuvable."));
    }

    /** Règle : ajouter un entretien à une candidature ENVOYE la fait passer à ENTRETIEN. */
    private void appliquer(Long utilisateurId, Entretien e, EntretienRequest d) {
        Candidature c = candidatures.charger(utilisateurId, d.candidatureId());
        if (c.getStatut() == Statut.ENVOYE) {
            candidatures.changerStatut(c, Statut.ENTRETIEN);
        }
        e.setCandidature(c);
        e.setDateHeure(d.dateHeure());
        e.setMode(d.mode());
        e.setLieuOuLien(d.lieuOuLien());
        e.setNotes(d.notes());
    }
}
