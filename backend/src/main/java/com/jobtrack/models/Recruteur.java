package com.jobtrack.models;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Compte recruteur. Table « recruteur ».
 * Recruteur 0..* — 1 Entreprise. Le compte n'est créé qu'une fois l'email vérifié et
 * l'entreprise de son domaine ACCEPTEE : on la retrouve par le domaine de l'email,
 * le recruteur ne la choisit jamais lui-même.
 */
@Entity
@Table(name = "recruteur")
@Getter
@Setter
@NoArgsConstructor
public class Recruteur extends Utilisateur {

    /** Entreprise vérifiée correspondant au domaine de son email. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entreprise_id", nullable = false)
    private Entreprise entreprise;

    /** Poste occupé, ex. « Chargée de recrutement ». */
    private String fonction;
}
