package com.jobtrack;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Entreprises, candidatures (statuts, historique, relances) et entretiens. */
@SpringBootTest
@ActiveProfiles("h2")
class CandidatureApiTest {

    @Autowired
    private WebApplicationContext contexte;

    private MockMvc mvc;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte).apply(springSecurity()).build();
    }

    private static RequestPostProcessor nouvelUtilisateur() {
        String sub = "test-" + UUID.randomUUID();
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ETUDIANT")).jwt(j -> j.subject(sub).claim("email", sub + "@test.local")
                .claim("given_name", "Test").claim("family_name", "Utilisateur"));
    }

    private long creer(RequestPostProcessor jeton, String url, String json) throws Exception {
        String reponse = mvc.perform(post(url).with(jeton).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(reponse);
        if (!m.find()) {
            throw new AssertionError("id absent : " + reponse);
        }
        return Long.parseLong(m.group(1));
    }

    private long candidature(RequestPostProcessor jeton, long entrepriseId, String date) throws Exception {
        return creer(jeton, "/api/candidatures", "{\"poste\":\"Developpeur Java\",\"type\":\"STAGE\","
                + "\"dateEnvoi\":\"" + date + "\",\"entrepriseId\":" + entrepriseId + "}");
    }

    private void statut(RequestPostProcessor jeton, long id, String statut, int attendu) throws Exception {
        mvc.perform(patch("/api/candidatures/" + id + "/statut").with(jeton)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"" + statut + "\"}"))
                .andExpect(status().is(attendu));
    }

    @Test
    void nouvelleCandidatureEstEnvoyeeAvecHistorique() throws Exception {
        RequestPostProcessor jeton = nouvelUtilisateur();
        long e = creer(jeton, "/api/entreprises", "{\"nom\":\"Atlas\"}");
        long c = candidature(jeton, e, "2026-12-01");

        mvc.perform(get("/api/candidatures/" + c).with(jeton))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ENVOYE"))
                .andExpect(jsonPath("$.entrepriseNom").value("Atlas"))
                .andExpect(jsonPath("$.historique.length()").value(1))
                .andExpect(jsonPath("$.historique[0].ancienStatut").doesNotExist())
                .andExpect(jsonPath("$.historique[0].nouveauStatut").value("ENVOYE"));
    }

    @Test
    void transitionsDeStatut() throws Exception {
        RequestPostProcessor jeton = nouvelUtilisateur();
        long e = creer(jeton, "/api/entreprises", "{\"nom\":\"Atlas\"}");
        long c = candidature(jeton, e, "2026-12-01");

        statut(jeton, c, "ENVOYE", 409);
        statut(jeton, c, "REFUSE", 200);
        statut(jeton, c, "ACCEPTE", 409); // REFUSE est final
        statut(jeton, c, "FINI", 400);

        mvc.perform(get("/api/candidatures/" + c).with(jeton))
                .andExpect(jsonPath("$.historique.length()").value(2))
                .andExpect(jsonPath("$.historique[0].ancienStatut").value("ENVOYE"))
                .andExpect(jsonPath("$.historique[0].nouveauStatut").value("REFUSE"));
    }

    @Test
    void unEntretienFaitPasserAEntretienEtApparaitDansLeCalendrier() throws Exception {
        RequestPostProcessor jeton = nouvelUtilisateur();
        long e = creer(jeton, "/api/entreprises", "{\"nom\":\"Atlas\"}");
        long c = candidature(jeton, e, "2026-12-01");
        long ent = creer(jeton, "/api/entretiens", "{\"candidatureId\":" + c
                + ",\"dateHeure\":\"2026-12-20T14:30:00\",\"mode\":\"VISIO\",\"lieuOuLien\":\"https://meet\"}");

        mvc.perform(get("/api/candidatures/" + c).with(jeton)).andExpect(jsonPath("$.statut").value("ENTRETIEN"));

        mvc.perform(get("/api/entretiens?debut=2026-12-01T00:00:00&fin=2027-01-01T00:00:00").with(jeton))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].poste").value("Developpeur Java"))
                .andExpect(jsonPath("$[0].entrepriseNom").value("Atlas"));
        mvc.perform(get("/api/entretiens?debut=2027-01-01T00:00:00&fin=2027-02-01T00:00:00").with(jeton))
                .andExpect(jsonPath("$.length()").value(0));

        // Un 2e entretien ne change plus le statut ; supprimer un entretien ne le fait pas revenir en arrière
        creer(jeton, "/api/entretiens", "{\"candidatureId\":" + c
                + ",\"dateHeure\":\"2026-12-22T10:00:00\",\"mode\":\"PRESENTIEL\"}");
        mvc.perform(delete("/api/entretiens/" + ent).with(jeton)).andExpect(status().isNoContent());
        mvc.perform(get("/api/candidatures/" + c).with(jeton))
                .andExpect(jsonPath("$.statut").value("ENTRETIEN"))
                .andExpect(jsonPath("$.historique.length()").value(2));
    }

    @Test
    void uneEntrepriseLieeADesCandidaturesNePeutPasEtreSupprimee() throws Exception {
        RequestPostProcessor jeton = nouvelUtilisateur();
        long e = creer(jeton, "/api/entreprises", "{\"nom\":\"Atlas\"}");
        long c = candidature(jeton, e, "2026-12-01");

        mvc.perform(delete("/api/entreprises/" + e).with(jeton)).andExpect(status().isConflict());
        mvc.perform(delete("/api/candidatures/" + c).with(jeton)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/entreprises/" + e).with(jeton)).andExpect(status().isNoContent());
    }

    @Test
    void unAutreUtilisateurNeVoitRien() throws Exception {
        RequestPostProcessor alice = nouvelUtilisateur();
        RequestPostProcessor bob = nouvelUtilisateur();
        long e = creer(alice, "/api/entreprises", "{\"nom\":\"Atlas\"}");
        long c = candidature(alice, e, "2026-12-01");

        mvc.perform(get("/api/entreprises/" + e).with(bob)).andExpect(status().isNotFound());
        mvc.perform(get("/api/candidatures/" + c).with(bob)).andExpect(status().isNotFound());
        mvc.perform(get("/api/candidatures").with(bob)).andExpect(jsonPath("$.totalElements").value(0));
        // Bob ne peut pas rattacher sa candidature à l'entreprise d'Alice, ni planifier sur la candidature d'Alice
        mvc.perform(post("/api/candidatures").with(bob).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"poste\":\"X\",\"type\":\"STAGE\",\"dateEnvoi\":\"2026-12-01\",\"entrepriseId\":" + e + "}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/entretiens").with(bob).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"candidatureId\":" + c + ",\"dateHeure\":\"2026-12-20T14:30:00\",\"mode\":\"VISIO\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unDocumentLieDoitEtreDuBonType() throws Exception {
        RequestPostProcessor jeton = nouvelUtilisateur();
        byte[] pdf = "%PDF-1.4\n%%EOF".getBytes(StandardCharsets.US_ASCII);
        String rep = mvc.perform(multipart("/api/documents")
                        .file(new MockMultipartFile("fichier", "lettre.pdf", "application/pdf", pdf))
                        .param("type", "LETTRE").with(jeton))
                .andReturn().getResponse().getContentAsString();
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(rep);
        m.find();
        long lettre = Long.parseLong(m.group(1));
        long e = creer(jeton, "/api/entreprises", "{\"nom\":\"Atlas\"}");

        mvc.perform(post("/api/candidatures").with(jeton).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"poste\":\"X\",\"type\":\"STAGE\",\"dateEnvoi\":\"2026-12-01\",\"entrepriseId\":"
                                + e + ",\"cvId\":" + lettre + "}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/candidatures").with(jeton).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"poste\":\"X\",\"type\":\"STAGE\",\"dateEnvoi\":\"2026-12-01\",\"entrepriseId\":"
                                + e + ",\"lettreId\":" + lettre + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lettreNom").value("lettre"));
    }

    @Test
    void relancesListeFiltresEtValidation() throws Exception {
        RequestPostProcessor jeton = nouvelUtilisateur();
        long atlas = creer(jeton, "/api/entreprises", "{\"nom\":\"Atlas\"}");
        long orion = creer(jeton, "/api/entreprises", "{\"nom\":\"Orion\"}");
        candidature(jeton, atlas, LocalDate.now().minusDays(10).toString()); // à relancer
        candidature(jeton, orion, LocalDate.now().minusDays(9).toString());  // trop récente
        long refusee = candidature(jeton, orion, LocalDate.now().minusDays(30).toString());
        statut(jeton, refusee, "REFUSE", 200);                               // a reçu une réponse

        mvc.perform(get("/api/candidatures/relances").with(jeton))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].entrepriseNom").value("Atlas"));

        mvc.perform(get("/api/candidatures?entrepriseId=" + orion).with(jeton))
                .andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/api/candidatures?statut=REFUSE").with(jeton))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/entreprises?q=orI").with(jeton))
                .andExpect(jsonPath("$.contenu.length()").value(1));

        mvc.perform(post("/api/candidatures").with(jeton).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"poste\":\"\",\"type\":\"STAGE\",\"dateEnvoi\":\"2999-01-01\",\"entrepriseId\":" + atlas + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.length()").value(2));

        mvc.perform(put("/api/entreprises/" + atlas).with(jeton).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Atlas SA\",\"contactEmail\":\"pas-un-email\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void triSurUnChampInconnuRenvoie400() throws Exception {
        mvc.perform(get("/api/candidatures?sort=inexistant").with(nouvelUtilisateur()))
                .andExpect(status().isBadRequest());
    }
}
