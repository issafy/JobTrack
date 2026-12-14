package com.jobtrack.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Classe mère des comptes : chaque utilisateur est soit un {@link Etudiant}, soit un {@link Recruteur}.
 * Héritage JOINED : une table « utilisateur » (champs communs) + une table par sous-classe,
 * reliées par le même id.
 *
 * Pas de mot de passe : il est géré par Keycloak. Le lien avec le compte Keycloak se fait
 * par keycloakId (claim « sub » du jeton JWT).
 */
@Entity
@Table(name = "utilisateur")
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@Setter
@NoArgsConstructor
public abstract class Utilisateur {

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
