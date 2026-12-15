package com.jobtrack;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jobtrack.models.Role;
import com.jobtrack.repositories.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Endpoints /api/admin/** (super admin) et séparation des rôles, sur les comptes du seed Liquibase. */
@SpringBootTest
@ActiveProfiles("h2")
class AdminApiTest {

    private static final RequestPostProcessor ADMIN = jwt()
            .authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"))
            .jwt(j -> j.subject("1f0a9c2e-5b7d-4e3a-8c61-2d4f6a8b0c1e").claim("email", "admin@jobtrack.local")
                    .claim("given_name", "Super").claim("family_name", "Admin"));
    private static final RequestPostProcessor ETUDIANT = jwt()
            .authorities(new SimpleGrantedAuthority("ROLE_ETUDIANT"))
            .jwt(j -> j.subject("8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b").claim("email", "demo@jobtrack.local")
                    .claim("given_name", "Camille").claim("family_name", "Martin"));

    @Autowired
    private WebApplicationContext contexte;

    @Autowired
    private UtilisateurRepository utilisateurs;

    private MockMvc mvc;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte).apply(springSecurity()).build();
    }

    private long idDe(String email) {
        return utilisateurs.findAll().stream().filter(u -> u.getEmail().equals(email)).findFirst().orElseThrow().getId();
    }

    @Test
    void leSeedDonneLesRoles() {
        org.assertj.core.api.Assertions.assertThat(utilisateurs.findById(idDe("admin@jobtrack.local")).orElseThrow().getRole())
                .isEqualTo(Role.SUPER_ADMIN);
        org.assertj.core.api.Assertions.assertThat(utilisateurs.findById(idDe("binta.sow@jobtrack.local")).orElseThrow().getRole())
                .isEqualTo(Role.ETUDIANT);
    }

    @Test
    void unEtudiantNAccedePasAuxEndpointsAdmin() throws Exception {
        for (String url : new String[] {"/api/admin/etudiants", "/api/admin/etudiants/1", "/api/admin/statistiques"}) {
            mvc.perform(get(url).with(ETUDIANT))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403))
                    .andExpect(jsonPath("$.message").value("Accès refusé : votre rôle ne permet pas cette action."));
        }
    }

    @Test
    void leSuperAdminNAccedePasAuxEndpointsEtudiant() throws Exception {
        for (String url : new String[] {"/api/candidatures", "/api/entreprises", "/api/documents", "/api/entretiens",
                "/api/statistiques", "/api/candidatures/relances"}) {
            mvc.perform(get(url).with(ADMIN)).andExpect(status().isForbidden());
        }
        mvc.perform(get("/api/utilisateurs/moi").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("SUPER_ADMIN"));
    }

    @Test
    void listeDesEtudiantsAvecRechercheEtTri() throws Exception {
        // Comptes du seed uniquement (les autres tests créent des comptes @test.local)
        mvc.perform(get("/api/admin/etudiants?q=@jobtrack.local&sort=nom,asc").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3)) // l'admin n'est pas un étudiant
                .andExpect(jsonPath("$.contenu[0].nom").value("Ba"))
                .andExpect(jsonPath("$.contenu[0].nbCandidatures").value(1))
                .andExpect(jsonPath("$.contenu[1].nom").value("Martin"))
                .andExpect(jsonPath("$.contenu[1].nbCandidatures").value(12))
                .andExpect(jsonPath("$.contenu[2].nom").value("Sow"))
                .andExpect(jsonPath("$.contenu[2].nbCandidatures").value(3));

        mvc.perform(get("/api/admin/etudiants?q=SOW").with(ADMIN))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.contenu[0].email").value("binta.sow@jobtrack.local"));

        mvc.perform(get("/api/admin/etudiants?sort=keycloakId").with(ADMIN)).andExpect(status().isBadRequest());
    }

    @Test
    void ficheDUnEtudiant() throws Exception {
        mvc.perform(get("/api/admin/etudiants/" + idDe("demo@jobtrack.local")).with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prenom").value("Camille"))
                .andExpect(jsonPath("$.nbEntreprises").value(6))
                .andExpect(jsonPath("$.statistiques.total").value(12))
                .andExpect(jsonPath("$.statistiques.tauxEntretien").value(41.7));

        // L'admin n'a pas de fiche étudiant ; id inconnu : 404 aussi
        mvc.perform(get("/api/admin/etudiants/" + idDe("admin@jobtrack.local")).with(ADMIN)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/etudiants/999999").with(ADMIN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Étudiant introuvable."));
    }

    @Test
    void statistiquesGlobales() throws Exception {
        // Valeurs minimales : d'autres tests du même contexte ajoutent des données
        mvc.perform(get("/api/admin/statistiques").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nbEtudiants").value(greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.nbEntreprises").value(greaterThanOrEqualTo(9)))
                .andExpect(jsonPath("$.nbCandidatures").value(greaterThanOrEqualTo(16)))
                .andExpect(jsonPath("$.nbEntretiens").value(greaterThanOrEqualTo(8)))
                .andExpect(jsonPath("$.parStatut.ACCEPTE").value(greaterThanOrEqualTo(2)));
    }
}
