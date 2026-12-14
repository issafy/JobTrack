package com.jobtrack.dto;

import com.jobtrack.models.Statut;
import java.util.List;
import java.util.Map;

/**
 * Tableau de bord. Les taux sont en pourcentage (0 à 100, une décimale), 0 s'il n'y a aucune candidature.
 * « parStatut » contient toujours les 4 statuts, même à 0 (pratique pour un graphique).
 */
public record StatistiquesResponse(
        long total,
        Map<Statut, Long> parStatut,
        double tauxEntretien,
        double tauxAcceptation,
        List<EnvoiMois> envoisParMois) {

    /** mois au format « 2026-12 ». */
    public record EnvoiMois(String mois, long nombre) {}
}
