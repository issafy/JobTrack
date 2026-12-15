package com.jobtrack.dto;

/** Ligne de la liste des étudiants (vue super admin). */
public record EtudiantResponse(Long id, String email, String nom, String prenom, long nbCandidatures) {}
