package com.jobtrack.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Deux usages de la même classe :
 * <ul>
 *   <li><b>Fiche privée d'un étudiant</b> : utilisateur = l'étudiant ; domaineEmail et statutValidation sont null.</li>
 *   <li><b>Entreprise vérifiée</b> (demandée par un recruteur, validée par l'admin) : utilisateur = null ;
 *       domaineEmail renseigné (ex. « entreprise.com ») ; statutValidation EN_ATTENTE → ACCEPTEE ou REFUSEE.</li>
 * </ul>
 * Utilisateur 0..1 — 0..* Entreprise ; Entreprise 1 — 0..* Candidature ; Entreprise 1 — 0..* Recruteur.
 */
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

    /** Domaine des adresses des recruteurs, sans « @ » (ex. « entreprise.com »). Null pour une fiche d'étudiant. */
    @Column(unique = true)
    private String domaineEmail;

    /** Null pour une fiche d'étudiant. */
    @Enumerated(EnumType.STRING)
    @Column(length = 12)
    private StatutValidation statutValidation;

    private LocalDateTime dateDemande;

    /** Date d'acceptation ou de refus par l'administrateur. */
    private LocalDateTime dateDecision;

    /** Propriétaire de la fiche privée ; null pour une entreprise vérifiée (elle appartient à la plateforme). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id")
    private Utilisateur utilisateur;
}
