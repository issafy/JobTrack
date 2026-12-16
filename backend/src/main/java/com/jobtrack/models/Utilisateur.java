package com.jobtrack.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

/**
 * Un compte de l'application : un étudiant (possède entreprises, candidatures et documents)
 * ou un super administrateur (consultation globale, voir {@link Role}).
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

    /** Les comptes créés à la première connexion sont des étudiants ; les autres rôles viennent du seed. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.ETUDIANT;

    /** Préférence : envoyer chaque nouvelle candidature par e-mail à l'entreprise (modifiable à chaque saisie). */
    @ColumnDefault("false")
    @Column(nullable = false)
    private boolean envoiAutomatique = false;
}
