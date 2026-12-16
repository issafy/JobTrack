package com.jobtrack.models;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

/**
 * Utilisateur 1 — 0..* Candidature ; Entreprise 1 — 0..* Candidature ;
 * Candidature 0..* — 0..1 Document (cv) et 0..* — 0..1 Document (lettre) ;
 * Candidature 1 — 0..* Entretien ; Candidature 1 — 0..* HistoriqueStatut.
 */
@Entity
@Table(name = "candidature")
@Getter
@Setter
@NoArgsConstructor
public class Candidature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String poste;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TypeCandidature type;

    @Column(nullable = false)
    private LocalDate dateEnvoi;

    /** Toute nouvelle candidature est ENVOYE. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Statut statut = Statut.ENVOYE;

    private String source;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entreprise_id", nullable = false)
    private Entreprise entreprise;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cv_id")
    private Document cv;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lettre_id")
    private Document lettre;

    /** Envoi par e-mail à l'entreprise : null si non demandé. */
    @Enumerated(EnumType.STRING)
    @Column(length = 15)
    private StatutEmail statutEmail;

    /** Adresse à laquelle la candidature a été envoyée (ou tentée). */
    private String emailDestinataire;

    private LocalDateTime emailDate;

    /** Dernière relance envoyée à l'entreprise (null : jamais relancée). Le délai avant relance repart de là. */
    private LocalDateTime derniereRelance;

    @ColumnDefault("0")
    @Column(nullable = false)
    private int nbRelances = 0;

    /** Supprimer une candidature supprime ses entretiens et son historique. */
    @OneToMany(mappedBy = "candidature", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dateHeure ASC")
    private List<Entretien> entretiens = new ArrayList<>();

    @OneToMany(mappedBy = "candidature", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("date DESC")
    private List<HistoriqueStatut> historique = new ArrayList<>();
}
