package com.jobtrack.models;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Utilisateur 1 — 0..* Document. Un document peut servir à plusieurs candidatures. PDF, 5 Mo max. */
@Entity
@Table(name = "document")
@Getter
@Setter
@NoArgsConstructor
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TypeDocument type;

    /** Chemin relatif dans le dossier de stockage, jamais exposé au client. */
    @Column(nullable = false)
    private String cheminFichier;

    @Column(nullable = false)
    private LocalDate dateAjout;

    /** Taille en octets. */
    private long taille;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;
}
