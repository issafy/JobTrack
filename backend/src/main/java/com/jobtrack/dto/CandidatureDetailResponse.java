package com.jobtrack.dto;

import com.jobtrack.models.Candidature;
import com.jobtrack.models.Statut;
import com.jobtrack.models.StatutEmail;
import com.jobtrack.models.TypeCandidature;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Fiche d'une candidature : les champs de la liste + l'historique daté des statuts (plus récent d'abord).
 * Les entretiens s'obtiennent avec GET /api/entretiens?candidatureId=.
 */
public record CandidatureDetailResponse(
        Long id, String poste, TypeCandidature type, LocalDate dateEnvoi, Statut statut,
        String source, String notes,
        Long entrepriseId, String entrepriseNom,
        Long cvId, String cvNom, Long lettreId, String lettreNom,
        StatutEmail statutEmail, String emailDestinataire, LocalDateTime emailDate,
        LocalDateTime derniereRelance, int nbRelances,
        List<Changement> historique) {

    public record Changement(Statut ancienStatut, Statut nouveauStatut, LocalDateTime date) {}

    public static CandidatureDetailResponse de(Candidature c) {
        CandidatureResponse r = CandidatureResponse.de(c);
        List<Changement> historique = c.getHistorique().stream()
                .map(h -> new Changement(h.getAncienStatut(), h.getNouveauStatut(), h.getDate()))
                .toList();
        return new CandidatureDetailResponse(
                r.id(), r.poste(), r.type(), r.dateEnvoi(), r.statut(), r.source(), r.notes(),
                r.entrepriseId(), r.entrepriseNom(), r.cvId(), r.cvNom(), r.lettreId(), r.lettreNom(),
                r.statutEmail(), r.emailDestinataire(), r.emailDate(),
                r.derniereRelance(), r.nbRelances(),
                historique);
    }
}
