package com.jobtrack;

import static org.assertj.core.api.Assertions.assertThat;

import com.jobtrack.security.RolesDepuisBase;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;

/** Le rôle vient de la base, pas du jeton : c'est ce que vérifie le convertisseur branché dans SecurityConfig. */
@SpringBootTest
@ActiveProfiles("h2")
class RolesDepuisBaseTest {

    @Autowired
    private RolesDepuisBase convertisseur;

    private static Jwt jeton(String sub, String email, boolean emailVerifie) {
        return Jwt.withTokenValue("t").header("alg", "none").subject(sub).claim("email", email)
                .claim("email_verified", emailVerifie)
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
    }

    private String role(String sub, String email) {
        return convertisseur.convert(jeton(sub, email, true)).getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).findFirst().orElseThrow();
    }

    @Test
    void roleLuEnBase() {
        assertThat(role("1f0a9c2e-5b7d-4e3a-8c61-2d4f6a8b0c1e", "admin@jobtrack.local")).isEqualTo("ROLE_SUPER_ADMIN");
        assertThat(role("8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b", "demo@jobtrack.local")).isEqualTo("ROLE_ETUDIANT");
    }

    @Test
    void nouveauCompteKeycloakDevientEtudiant() {
        assertThat(role("kc-nouveau-role", "nouveau-role@test.local")).isEqualTo("ROLE_ETUDIANT");
    }

    @Test
    void adresseNonVerifieeAucunRole() {
        // Même le super admin n'a aucun droit tant que son adresse n'est pas vérifiée
        assertThat(convertisseur.convert(jeton("1f0a9c2e-5b7d-4e3a-8c61-2d4f6a8b0c1e", "admin@jobtrack.local", false))
                .getAuthorities()).isEmpty();
    }
}
