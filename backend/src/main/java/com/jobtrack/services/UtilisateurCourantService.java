package com.jobtrack.services;

import com.jobtrack.models.Utilisateur;
import com.jobtrack.repositories.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Retrouve l'utilisateur local correspondant au jeton Keycloak.
 *
 * Au premier appel, le compte local est créé à partir des informations du jeton.
 */
@Service
@RequiredArgsConstructor
public class UtilisateurCourantService {

    private final UtilisateurRepository utilisateurs;

    @Transactional
    public Utilisateur depuis(Jwt jwt) {
        Utilisateur u = utilisateurs.findByKeycloakId(jwt.getSubject())
                .orElseGet(() -> creer(jwt));
        synchroniser(u, jwt);
        return u;
    }

    /** L'étudiant choisit si ses nouvelles candidatures partent par e-mail par défaut. */
    @Transactional
    public Utilisateur changerPreferences(Jwt jwt, boolean envoiAutomatique) {
        Utilisateur u = depuis(jwt);
        u.setEnvoiAutomatique(envoiAutomatique);
        return u;
    }

    private Utilisateur creer(Jwt jwt) {
        Utilisateur u = new Utilisateur();
        u.setKeycloakId(jwt.getSubject());
        synchroniser(u, jwt);
        return utilisateurs.save(u);
    }

    /** Nom, prénom et email sont gérés dans Keycloak : on recopie les valeurs du jeton. */
    private static void synchroniser(Utilisateur u, Jwt jwt) {
        u.setEmail(jwt.getClaimAsString("email"));
        u.setPrenom(jwt.getClaimAsString("given_name"));
        u.setNom(jwt.getClaimAsString("family_name"));
    }
}
