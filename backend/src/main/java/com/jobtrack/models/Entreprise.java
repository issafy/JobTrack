package com.jobtrack.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Utilisateur 1 — 0..* Entreprise ; Entreprise 1 — 0..* Candidature. */
@Entity
@Table(name = "entreprise")
@Getter
@Setter
@NoArgsConstructor
public class Entreprise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    private String secteur;
    private String ville;
    private String siteWeb;
    private String contactNom;
    private String contactEmail;
    private String contactTel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;
}
