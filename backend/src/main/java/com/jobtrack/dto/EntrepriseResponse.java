package com.jobtrack.dto;

import com.jobtrack.models.Entreprise;

public record EntrepriseResponse(
        Long id, String nom, String secteur, String ville, String siteWeb,
        String contactNom, String contactEmail, String contactTel) {

    public static EntrepriseResponse de(Entreprise e) {
        return new EntrepriseResponse(e.getId(), e.getNom(), e.getSecteur(), e.getVille(), e.getSiteWeb(),
                e.getContactNom(), e.getContactEmail(), e.getContactTel());
    }
}
