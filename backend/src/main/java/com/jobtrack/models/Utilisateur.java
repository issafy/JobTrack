package com.jobtrack.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * L'étudiant : seul acteur de l'application. Possède entreprises, candidatures et documents.
 *
 * Pas de mot de passe : il est géré par Keycloak. Le lien avec le compte Keycloak se fait
 * par keycloakId (claim « sub » du jeton JWT).
 */
@Entity
@Table(name = "utilisateur")
@Getter
@Setter
@NoArgsConstructor
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String keycloakId;

    @Column(nullable = false, unique = true)
    private String email;

    private String nom;

    private String prenom;
}
