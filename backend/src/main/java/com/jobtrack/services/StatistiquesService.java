package com.jobtrack.services;

import com.jobtrack.dto.StatistiquesResponse;
import com.jobtrack.dto.StatistiquesResponse.EnvoiMois;
import com.jobtrack.models.Statut;
import com.jobtrack.repositories.CandidatureRepository;
import com.jobtrack.repositories.EntretienRepository;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StatistiquesService {

    private final CandidatureRepository candidatures;
    private final EntretienRepository entretiens;

    @Transactional(readOnly = true)
    public StatistiquesResponse calculer(Long utilisateurId) {
        long total = candidatures.countByUtilisateurId(utilisateurId);

        Map<Statut, Long> parStatut = new EnumMap<>(Statut.class);
        for (Statut statut : Statut.values()) {
            parStatut.put(statut, candidatures.countByUtilisateurIdAndStatut(utilisateurId, statut));
        }

        long avecEntretien = entretiens.compterCandidaturesAvecEntretien(utilisateurId);
        double tauxEntretien = pourcentage(avecEntretien, total);
        double tauxAcceptation = pourcentage(parStatut.get(Statut.ACCEPTE), total);

        List<EnvoiMois> envois = candidatures.compterEnvoisParMois(utilisateurId).stream()
                .map(ligne -> new EnvoiMois(
                        String.format("%04d-%02d", ((Number) ligne[0]).intValue(), ((Number) ligne[1]).intValue()),
                        ((Number) ligne[2]).longValue()))
                .toList();

        return new StatistiquesResponse(total, parStatut, tauxEntretien, tauxAcceptation, envois);
    }

    private static double pourcentage(long partie, long total) {
        if (total == 0) {
            return 0;
        }
        return Math.round(partie * 1000.0 / total) / 10.0;
    }
}
