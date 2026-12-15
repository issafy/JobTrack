package com.jobtrack.dto;

/** Fiche d'un étudiant (vue super admin) : profil, volumes et ses statistiques de candidature. */
public record EtudiantDetailResponse(
        Long id, String email, String nom, String prenom,
        long nbEntreprises, long nbDocuments, StatistiquesResponse statistiques) {}
