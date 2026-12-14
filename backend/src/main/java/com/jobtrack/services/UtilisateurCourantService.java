package com.jobtrack.services;

import com.jobtrack.models.Etudiant;
import com.jobtrack.models.Utilisateur;
import com.jobtrack.repositories.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Retrouve l'utilisateur local correspondant au jeton Keycloak.
 *
 * Au premier appel, le compte local est créé comme {@link Etudiant}. Un recruteur n'est JAMAIS
 * créé ici : il faudra vérifier son email et l'entreprise ACCEPTEE de son domaine avant de créer
 * un {@link com.jobtrack.models.Recruteur} (flux à implémenter).
 */
@Service
@RequiredArgsConstructor
public class UtilisateurCourantService {

    private final UtilisateurRepository utilisateurs;

    @Transactional
    public Utilisateur depuis(Jwt jwt) {
        Utilisateur u = utilisateurs.findByKeycloakId(jwt.getSubject())
                .orElseGet(() -> creerEtudiant(jwt));
        synchroniser(u, jwt);
        return u;
    }

    private Utilisateur creerEtudiant(Jwt jwt) {
        Etudiant e = new Etudiant();
        e.setKeycloakId(jwt.getSubject());
        synchroniser(e, jwt);
        return utilisateurs.save(e);
    }

    /** Nom, prénom et email sont gérés dans Keycloak : on recopie les valeurs du jeton. */
    private static void synchroniser(Utilisateur u, Jwt jwt) {
        u.setEmail(jwt.getClaimAsString("email"));
        u.setPrenom(jwt.getClaimAsString("given_name"));
        u.setNom(jwt.getClaimAsString("family_name"));
    }
}
