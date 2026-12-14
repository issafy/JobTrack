package com.jobtrack.models;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Compte recruteur. Table « recruteur ». */
@Entity
@Table(name = "recruteur")
@Getter
@Setter
@NoArgsConstructor
public class Recruteur extends Utilisateur {

    /** Nom de la société du recruteur. */
    private String societe;

    /** Poste occupé, ex. « Chargée de recrutement ». */
    private String fonction;
}
