package com.jobtrack.dto;

import com.jobtrack.models.Statut;
import java.util.Map;

/**
 * Statistiques de toute la plateforme (vue super admin).
 * Taux en pourcentage (une décimale), calculés comme pour un étudiant mais sur toutes les candidatures.
 */
public record StatistiquesGlobalesResponse(
        long nbEtudiants,
        long nbEntreprises,
        long nbCandidatures,
        long nbEntretiens,
        long nbDocuments,
        Map<Statut, Long> parStatut,
        double tauxEntretien,
        double tauxAcceptation) {}
