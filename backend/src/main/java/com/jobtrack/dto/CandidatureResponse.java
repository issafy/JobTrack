package com.jobtrack.dto;

import com.jobtrack.models.Candidature;
import com.jobtrack.models.Document;
import com.jobtrack.models.StatutEmail;
import com.jobtrack.models.Statut;
import com.jobtrack.models.TypeCandidature;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Une candidature dans une liste. cvId / lettreId sont null quand aucun document n'est lié.
 * statutEmail : résultat de l'envoi à l'entreprise (null si l'envoi n'a pas été demandé).
 * derniereRelance / nbRelances : relances envoyées par e-mail (POST /api/candidatures/{id}/relance).
 */
public record CandidatureResponse(
        Long id, String poste, TypeCandidature type, LocalDate dateEnvoi, Statut statut,
        String source, String notes,
        Long entrepriseId, String entrepriseNom,
        Long cvId, String cvNom, Long lettreId, String lettreNom,
        StatutEmail statutEmail, String emailDestinataire, LocalDateTime emailDate,
        LocalDateTime derniereRelance, int nbRelances) {

    /** À appeler dans une transaction (entreprise, cv et lettre sont chargés à la demande). */
    public static CandidatureResponse de(Candidature c) {
        Document cv = c.getCv();
        Document lettre = c.getLettre();
        return new CandidatureResponse(
                c.getId(), c.getPoste(), c.getType(), c.getDateEnvoi(), c.getStatut(), c.getSource(), c.getNotes(),
                c.getEntreprise().getId(), c.getEntreprise().getNom(),
                cv == null ? null : cv.getId(), cv == null ? null : cv.getNom(),
                lettre == null ? null : lettre.getId(), lettre == null ? null : lettre.getNom(),
                c.getStatutEmail(), c.getEmailDestinataire(), c.getEmailDate(),
                c.getDerniereRelance(), c.getNbRelances());
    }
}
