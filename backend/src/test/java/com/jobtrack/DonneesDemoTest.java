package com.jobtrack;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Vérifie que le seeder Liquibase a bien inséré les données du compte de démonstration. */
@SpringBootTest
@ActiveProfiles("h2")
class DonneesDemoTest {

    /** Même « sub » que l'utilisateur demo@jobtrack.local du royaume Keycloak. */
    private static final RequestPostProcessor DEMO = jwt().authorities(new SimpleGrantedAuthority("ROLE_ETUDIANT")).jwt(j -> j
            .subject("8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b")
            .claim("email", "demo@jobtrack.local")
            .claim("given_name", "Camille")
            .claim("family_name", "Martin"));

    @Autowired
    private WebApplicationContext contexte;

    private MockMvc mvc;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte).apply(springSecurity()).build();
    }

    @Test
    void leCompteDeDemoRetrouveSesDonnees() throws Exception {
        mvc.perform(get("/api/entreprises").with(DEMO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(6));

        mvc.perform(get("/api/statistiques").with(DEMO))
                .andExpect(jsonPath("$.total").value(12))
                .andExpect(jsonPath("$.parStatut.ENVOYE").value(5))
                .andExpect(jsonPath("$.parStatut.ENTRETIEN").value(3))
                .andExpect(jsonPath("$.parStatut.ACCEPTE").value(1))
                .andExpect(jsonPath("$.parStatut.REFUSE").value(3))
                .andExpect(jsonPath("$.tauxEntretien").value(41.7))
                .andExpect(jsonPath("$.envoisParMois.length()").value(4));

        mvc.perform(get("/api/entretiens?debut=2026-12-01T00:00:00&fin=2027-01-01T00:00:00").with(DEMO))
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void lHistoriqueEstCoherentAvecLeStatut() throws Exception {
        String liste = mvc.perform(get("/api/candidatures?statut=ACCEPTE").with(DEMO))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(liste.replaceAll("(?s).*?\"id\":(\\d+).*", "$1"));

        mvc.perform(get("/api/candidatures/" + id).with(DEMO))
                .andExpect(jsonPath("$.historique.length()").value(3))
                .andExpect(jsonPath("$.historique[0].nouveauStatut").value("ACCEPTE"))
                .andExpect(jsonPath("$.historique[2].ancienStatut").doesNotExist());
    }
}
