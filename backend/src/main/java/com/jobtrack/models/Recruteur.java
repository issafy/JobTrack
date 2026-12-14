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
 * Recruteur 0..* — 0..1 Entreprise : facultatif, car l'entreprise n'est pas connue
 * à la création du compte (premier appel avec le jeton Keycloak).
 */
@Entity
@Table(name = "recruteur")
@Getter
@Setter
@NoArgsConstructor
public class Recruteur extends Utilisateur {

    /** Entreprise pour laquelle le recruteur travaille. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entreprise_id")
    private Entreprise entreprise;

    /** Poste occupé, ex. « Chargée de recrutement ». */
    private String fonction;
}
