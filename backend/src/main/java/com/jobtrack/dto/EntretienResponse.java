package com.jobtrack.dto;

import com.jobtrack.models.Candidature;
import com.jobtrack.models.Entretien;
import com.jobtrack.models.ModeEntretien;
import java.time.LocalDateTime;

/** Poste et entreprise inclus pour afficher l'entretien dans le calendrier sans autre requête. */
public record EntretienResponse(
        Long id, LocalDateTime dateHeure, ModeEntretien mode, String lieuOuLien, String notes,
        Long candidatureId, String poste, String entrepriseNom) {

    public static EntretienResponse de(Entretien e) {
        Candidature c = e.getCandidature();
        return new EntretienResponse(e.getId(), e.getDateHeure(), e.getMode(), e.getLieuOuLien(), e.getNotes(),
                c.getId(), c.getPoste(), c.getEntreprise().getNom());
    }
}
