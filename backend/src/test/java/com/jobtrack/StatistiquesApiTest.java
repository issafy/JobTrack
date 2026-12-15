package com.jobtrack;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Teste GET /api/statistiques : totaux, taux, envois par mois, isolation entre utilisateurs. */
@SpringBootTest
@ActiveProfiles("h2")
class StatistiquesApiTest {

    @Autowired
    private WebApplicationContext contexte;

    private MockMvc mvc;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte).apply(springSecurity()).build();
    }

    private static RequestPostProcessor nouvelUtilisateur() {
        String sub = "test-" + UUID.randomUUID();
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ETUDIANT")).jwt(j -> j
                .subject(sub)
                .claim("email", sub + "@test.local")
                .claim("given_name", "Test")
                .claim("family_name", "Utilisateur"));
    }

    private long creer(RequestPostProcessor jeton, String url, String json) throws Exception {
        String reponse = mvc.perform(post(url)
                        .with(jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(reponse);
        if (!m.find()) {
            throw new AssertionError("id absent de la réponse : " + reponse);
        }
        return Long.parseLong(m.group(1));
    }

    private long candidature(RequestPostProcessor jeton, long entrepriseId, String date) throws Exception {
        return creer(jeton, "/api/candidatures",
                "{\"poste\":\"Developpeur Java\",\"type\":\"STAGE\",\"dateEnvoi\":\"" + date + "\","
                        + "\"entrepriseId\":" + entrepriseId + "}");
    }

    @Test
    void sansCandidatureToutEstAZero() throws Exception {
        mvc.perform(get("/api/statistiques").with(nouvelUtilisateur()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.parStatut.ENVOYE").value(0))
                .andExpect(jsonPath("$.parStatut.ACCEPTE").value(0))
                .andExpect(jsonPath("$.tauxEntretien").value(0.0))
                .andExpect(jsonPath("$.tauxAcceptation").value(0.0))
                .andExpect(jsonPath("$.envoisParMois.length()").value(0));
    }

    @Test
    void calculeTotauxTauxEtEnvoisParMois() throws Exception {
        RequestPostProcessor jeton = nouvelUtilisateur();
        long entreprise = creer(jeton, "/api/entreprises", "{\"nom\":\"Atlas\"}");
        long c1 = candidature(jeton, entreprise, "2026-11-10");
        candidature(jeton, entreprise, "2026-12-01");
        candidature(jeton, entreprise, "2026-12-05");
        candidature(jeton, entreprise, "2026-12-06");

        // c1 : entretien puis accepté
        creer(jeton, "/api/entretiens",
                "{\"candidatureId\":" + c1 + ",\"dateHeure\":\"2026-12-20T14:30:00\",\"mode\":\"VISIO\"}");
        mvc.perform(patch("/api/candidatures/" + c1 + "/statut")
                        .with(jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"statut\":\"ACCEPTE\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/statistiques").with(jeton))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.parStatut.ENVOYE").value(3))
                .andExpect(jsonPath("$.parStatut.ACCEPTE").value(1))
                .andExpect(jsonPath("$.parStatut.REFUSE").value(0))
                .andExpect(jsonPath("$.tauxEntretien").value(25.0))
                .andExpect(jsonPath("$.tauxAcceptation").value(25.0))
                .andExpect(jsonPath("$.envoisParMois.length()").value(2))
                .andExpect(jsonPath("$.envoisParMois[0].mois").value("2026-11"))
                .andExpect(jsonPath("$.envoisParMois[0].nombre").value(1))
                .andExpect(jsonPath("$.envoisParMois[1].mois").value("2026-12"))
                .andExpect(jsonPath("$.envoisParMois[1].nombre").value(3));
    }

    @Test
    void lesChiffresNeVoientQueLesDonneesDeLUtilisateur() throws Exception {
        RequestPostProcessor alice = nouvelUtilisateur();
        long entreprise = creer(alice, "/api/entreprises", "{\"nom\":\"Atlas\"}");
        candidature(alice, entreprise, "2026-12-01");

        mvc.perform(get("/api/statistiques").with(nouvelUtilisateur()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void sansJetonRenvoie401() throws Exception {
        mvc.perform(get("/api/statistiques")).andExpect(status().isUnauthorized());
    }
}
