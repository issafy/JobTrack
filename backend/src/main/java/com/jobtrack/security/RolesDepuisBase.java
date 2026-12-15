package com.jobtrack.security;

import com.jobtrack.models.Utilisateur;
import com.jobtrack.services.UtilisateurCourantService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Transforme un jeton Keycloak valide en utilisateur authentifié, avec le rôle lu EN BASE :
 * ETUDIANT → ROLE_ETUDIANT, SUPER_ADMIN → ROLE_SUPER_ADMIN (utilisés par @PreAuthorize).
 * Au premier appel, le compte local est créé avec le rôle ETUDIANT.
 */
@Component
@RequiredArgsConstructor
public class RolesDepuisBase implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UtilisateurCourantService utilisateurs;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Utilisateur u = utilisateurs.depuis(jwt);
        return new JwtAuthenticationToken(
                jwt, List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name())), jwt.getSubject());
    }
}
