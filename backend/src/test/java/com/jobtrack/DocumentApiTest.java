package com.jobtrack;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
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

/** Teste les documents : upload PDF, refus des faux PDF, téléchargement, suppression, isolation. */
@SpringBootTest(properties = "app.storage.dir=target/test-uploads")
@ActiveProfiles("h2")
class DocumentApiTest {

    private static final byte[] PDF = "%PDF-1.4 contenu de test".getBytes(StandardCharsets.US_ASCII);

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

    private static long idDe(String reponse) {
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(reponse);
        if (!m.find()) {
            throw new AssertionError("id absent de la réponse : " + reponse);
        }
        return Long.parseLong(m.group(1));
    }

    private long creerJson(RequestPostProcessor jeton, String url, String json) throws Exception {
        return idDe(mvc.perform(post(url).with(jeton).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    private long envoyer(RequestPostProcessor jeton, String type) throws Exception {
        MockMultipartFile fichier = new MockMultipartFile("fichier", "mon-cv.pdf", "application/pdf", PDF);
        return idDe(mvc.perform(multipart("/api/documents").file(fichier).param("type", type).with(jeton))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    @Test
    void ajouterUnPdfPuisLeTelecharger() throws Exception {
        RequestPostProcessor jeton = nouvelUtilisateur();
        MockMultipartFile fichier = new MockMultipartFile("fichier", "mon-cv.pdf", "application/pdf", PDF);

        String reponse = mvc.perform(multipart("/api/documents").file(fichier).param("type", "CV").with(jeton))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nom").value("mon-cv"))
                .andExpect(jsonPath("$.type").value("CV"))
                .andExpect(jsonPath("$.taille").value(PDF.length))
                .andReturn().getResponse().getContentAsString();
        long id = idDe(reponse);

        mvc.perform(get("/api/documents/" + id + "/fichier").with(jeton))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(PDF));

        mvc.perform(get("/api/documents?type=CV").with(jeton))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/documents?type=LETTRE").with(jeton))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void refuseUnFichierQuiNEstPasUnPdfMemeAvecLeBonContentType() throws Exception {
        MockMultipartFile faux = new MockMultipartFile(
                "fichier", "virus.pdf", "application/pdf", "MZ<exe>".getBytes(StandardCharsets.US_ASCII));
        mvc.perform(multipart("/api/documents").file(faux).param("type", "CV").with(nouvelUtilisateur()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Seuls les fichiers PDF sont acceptés."));
    }

    @Test
    void refuseUnFichierVideOuTropGrosOuSansFichier() throws Exception {
        RequestPostProcessor jeton = nouvelUtilisateur();

        mvc.perform(multipart("/api/documents")
                        .file(new MockMultipartFile("fichier", "vide.pdf", "application/pdf", new byte[0]))
                        .param("type", "CV").with(jeton))
                .andExpect(status().isBadRequest());

        byte[] gros = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy(PDF, 0, gros, 0, PDF.length);
        mvc.perform(multipart("/api/documents")
                        .file(new MockMultipartFile("fichier", "gros.pdf", "application/pdf", gros))
                        .param("type", "CV").with(jeton))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Le fichier dépasse la taille maximale de 5 Mo."));

        mvc.perform(multipart("/api/documents").param("type", "CV").with(jeton))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unAutreUtilisateurNeVoitNiNeTelechargeNeSupprimePas() throws Exception {
        RequestPostProcessor alice = nouvelUtilisateur();
        RequestPostProcessor bob = nouvelUtilisateur();
        long id = envoyer(alice, "CV");

        mvc.perform(get("/api/documents/" + id).with(bob)).andExpect(status().isNotFound());
        mvc.perform(get("/api/documents/" + id + "/fichier").with(bob)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/documents/" + id).with(bob)).andExpect(status().isNotFound());
        mvc.perform(get("/api/documents").with(bob))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/documents/" + id).with(alice)).andExpect(status().isOk());
    }

    @Test
    void supprimerUnDocumentLeDetacheDesCandidatures() throws Exception {
        RequestPostProcessor jeton = nouvelUtilisateur();
        long cv = envoyer(jeton, "CV");
        long entreprise = creerJson(jeton, "/api/entreprises", "{\"nom\":\"Atlas\"}");
        long candidature = creerJson(jeton, "/api/candidatures",
                "{\"poste\":\"Developpeur Java\",\"type\":\"STAGE\",\"dateEnvoi\":\"2026-12-01\","
                        + "\"entrepriseId\":" + entreprise + ",\"cvId\":" + cv + "}");

        mvc.perform(get("/api/candidatures/" + candidature).with(jeton))
                .andExpect(jsonPath("$.cvId").value(cv));

        mvc.perform(delete("/api/documents/" + cv).with(jeton)).andExpect(status().isNoContent());

        mvc.perform(get("/api/documents/" + cv).with(jeton)).andExpect(status().isNotFound());
        mvc.perform(get("/api/candidatures/" + candidature).with(jeton))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cvId").doesNotExist());
    }

    @Test
    void sansJetonRenvoie401() throws Exception {
        mvc.perform(get("/api/documents")).andExpect(status().isUnauthorized());
    }
}
