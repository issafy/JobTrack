package com.jobtrack.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Création ou modification d'une fiche entreprise. */
public record EntrepriseRequest(
        @NotBlank(message = "Le nom est obligatoire.") @Size(max = 150, message = "150 caractères maximum.") String nom,
        @Size(max = 100, message = "100 caractères maximum.") String secteur,
        @Size(max = 100, message = "100 caractères maximum.") String ville,
        @Size(max = 255, message = "255 caractères maximum.") String siteWeb,
        @Size(max = 150, message = "150 caractères maximum.") String contactNom,
        @Email(message = "Adresse e-mail invalide.") @Size(max = 255, message = "255 caractères maximum.") String contactEmail,
        @Size(max = 30, message = "30 caractères maximum.") String contactTel) {}
