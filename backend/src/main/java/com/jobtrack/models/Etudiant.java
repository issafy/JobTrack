package com.jobtrack.models;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Acteur principal : suit ses propres candidatures. Table « etudiant ». */
@Entity
@Table(name = "etudiant")
@Getter
@Setter
@NoArgsConstructor
public class Etudiant extends Utilisateur {

    /** École ou université. */
    private String etablissement;

    /** Formation suivie, ex. « Master 2 TDSI ». */
    private String formation;
}
