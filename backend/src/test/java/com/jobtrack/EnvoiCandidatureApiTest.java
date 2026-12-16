package com.jobtrack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.mail.Address;
import jakarta.mail.BodyPart;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Envoi de la candidature par e-mail à l'entreprise (serveur SMTP simulé). */
@SpringBootTest(properties = "app.storage.dir=target/test-uploads")
@ActiveProfiles("h2")
class EnvoiCandidatureApiTest {

    private static final byte[] PDF = "%PDF-1.4 contenu de test".getBytes(StandardCharsets.US_ASCII);

    @MockitoBean
    private JavaMailSender smtp;

    @Autowired
    private WebApplicationContext contexte;

    private MockMvc mvc;
    private RequestPostProcessor etudiant;
    private String email;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte).apply(springSecurity()).build();
        reset(smtp);
        when(smtp.createMimeMessage()).thenAnswer(i -> new JavaMailSenderImpl().createMimeMessage());
        String sub = "envoi-" + UUID.randomUUID();
        email = sub + "@test.local";
        etudiant = jwt().authorities(new SimpleGrantedAuthority("ROLE_ETUDIANT")).jwt(j -> j.subject(sub)
                .claim("email", email).claim("given_name", "Awa").claim("family_name", "Diallo"));
    }

    private static long idDe(String json) {
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(json);
        assertThat(m.find()).isTrue();
        return Long.parseLong(m.group(1));
    }

    private long creer(String url, String json) throws Exception {
        return idDe(mvc.perform(post(url).with(etudiant).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private long document(String type, String nom) throws Exception {
        MockMultipartFile f = new MockMultipartFile("fichier", "f.pdf", "application/pdf", PDF);
        return idDe(mvc.perform(multipart("/api/documents").file(f).param("type", type).param("nom", nom).with(etudiant))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private long entreprise(String contactEmail) throws Exception {
        String contact = contactEmail == null ? "null" : "\"" + contactEmail + "\"";
        return creer("/api/entreprises", "{\"nom\":\"Société " + UUID.randomUUID() + "\",\"contactNom\":\"M. Sarr\",\"contactEmail\":" + contact + "}");
    }

    private String candidature(long entrepriseId, String extra) {
        return "{\"poste\":\"Développeur Java\",\"type\":\"STAGE\",\"dateEnvoi\":\"2026-12-01\",\"entrepriseId\":" + entrepriseId + extra + "}";
    }

    private static List<String> piecesJointes(MimeMessage m) throws Exception {
        List<String> noms = new ArrayList<>();
        MimeMultipart mixte = (MimeMultipart) m.getContent();
        for (int i = 0; i < mixte.getCount(); i++) {
            BodyPart p = mixte.getBodyPart(i);
            if (Part.ATTACHMENT.equalsIgnoreCase(p.getDisposition())) {
                noms.add(p.getFileName());
            }
        }
        return noms;
    }

    /** Contenu de la première partie du type donné (text/plain ou text/html), en parcourant toute l'arborescence MIME. */
    private static String partie(Part p, String type) throws Exception {
        if (p.isMimeType(type) && !Part.ATTACHMENT.equalsIgnoreCase(p.getDisposition())) {
            return (String) p.getContent();
        }
        if (p.isMimeType("multipart/*")) {
            Multipart mp = (Multipart) p.getContent();
            for (int i = 0; i < mp.getCount(); i++) {
                String trouve = partie(mp.getBodyPart(i), type);
                if (trouve != null) {
                    return trouve;
                }
            }
        }
        return null;
    }

    private MimeMessage envoyerCandidature(String poste, String extra) throws Exception {
        long ent = entreprise("rh@societe.test");
        mvc.perform(post("/api/candidatures").with(etudiant).contentType(MediaType.APPLICATION_JSON)
                        .content(candidature(ent, extra).replace("Développeur Java", poste)))
                .andExpect(status().isCreated());
        ArgumentCaptor<MimeMessage> envoye = ArgumentCaptor.forClass(MimeMessage.class);
        verify(smtp).send(envoye.capture());
        MimeMessage m = envoye.getValue();
        m.saveChanges();
        return m;
    }

    @Test
    void gabaritsHtmlEtTexteRemplis() throws Exception {
        long cv = document("CV", "CV Awa 2026");
        MimeMessage m = envoyerCandidature("Développeur Java", ",\"cvId\":" + cv + ",\"envoyerParEmail\":true");

        String html = partie(m, "text/html");
        String texte = partie(m, "text/plain");
        assertThat(html).contains("<!DOCTYPE html>", "Bonjour M. Sarr,", "Développeur Java", "un stage",
                "Pièce jointe", "CV Awa 2026.pdf", "mailto:" + email, "Awa Diallo", "1 décembre 2026");
        assertThat(html).doesNotContain("th:text", "th:if", "th:each", "xmlns:th", "${");
        assertThat(texte).contains("Bonjour M. Sarr,", "au poste de « Développeur Java »", "Pièce jointe :",
                "- CV Awa 2026.pdf", "Awa Diallo", email, "Candidature du 1 décembre 2026");
        assertThat(texte).doesNotContain("<", "[(", "[#");
    }

    @Test
    void valeursSaisiesEchappeesDansLeHtml() throws Exception {
        MimeMessage m = envoyerCandidature("<b>Dev</b> & Co", ",\"envoyerParEmail\":true");
        String html = partie(m, "text/html");
        assertThat(html).contains("&lt;b&gt;Dev&lt;/b&gt; &amp; Co").doesNotContain("<b>Dev</b>");
        assertThat(html).doesNotContain("Pièce jointe");
        assertThat(partie(m, "text/plain")).contains("« <b>Dev</b> & Co »");
    }

    @Test
    void caseCocheeEnvoieAvecCvEtLettreEnPiecesJointes() throws Exception {
        long ent = entreprise("rh@societe.test");
        long cv = document("CV", "CV Awa 2026");
        long lettre = document("LETTRE", "Lettre Java");

        mvc.perform(post("/api/candidatures").with(etudiant).contentType(MediaType.APPLICATION_JSON)
                        .content(candidature(ent, ",\"cvId\":" + cv + ",\"lettreId\":" + lettre + ",\"envoyerParEmail\":true")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statutEmail").value("ENVOYE"))
                .andExpect(jsonPath("$.emailDestinataire").value("rh@societe.test"))
                .andExpect(jsonPath("$.emailDate").isNotEmpty());

        ArgumentCaptor<MimeMessage> envoye = ArgumentCaptor.forClass(MimeMessage.class);
        verify(smtp).send(envoye.capture());
        MimeMessage m = envoye.getValue();
        assertThat(((Address[]) m.getRecipients(Message.RecipientType.TO))[0].toString()).isEqualTo("rh@societe.test");
        assertThat(m.getReplyTo()[0].toString()).isEqualTo(email);
        assertThat(m.getFrom()[0].toString()).contains("Awa Diallo via JobTrack").contains("candidatures@jobtrack.local");
        assertThat(m.getSubject()).isEqualTo("Candidature : Développeur Java — Awa Diallo");
        assertThat(piecesJointes(m)).containsExactly("CV Awa 2026.pdf", "Lettre Java.pdf");
    }

    @Test
    void preferenceUtiliseeQuandLaCaseEstAbsenteEtCaseQuiLaRemplace() throws Exception {
        long ent = entreprise("rh@societe.test");

        // Préférence désactivée par défaut : pas d'envoi
        mvc.perform(post("/api/candidatures").with(etudiant).contentType(MediaType.APPLICATION_JSON).content(candidature(ent, "")))
                .andExpect(jsonPath("$.statutEmail").doesNotExist());
        verify(smtp, never()).send(any(MimeMessage.class));

        mvc.perform(patch("/api/utilisateurs/moi/preferences").with(etudiant).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"envoiAutomatique\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.envoiAutomatique").value(true));
        mvc.perform(get("/api/utilisateurs/moi").with(etudiant)).andExpect(jsonPath("$.envoiAutomatique").value(true));

        // Préférence activée : envoi
        mvc.perform(post("/api/candidatures").with(etudiant).contentType(MediaType.APPLICATION_JSON).content(candidature(ent, "")))
                .andExpect(jsonPath("$.statutEmail").value("ENVOYE"));
        verify(smtp).send(any(MimeMessage.class));

        // La case décochée l'emporte sur la préférence
        clearInvocations(smtp);
        mvc.perform(post("/api/candidatures").with(etudiant).contentType(MediaType.APPLICATION_JSON)
                        .content(candidature(ent, ",\"envoyerParEmail\":false")))
                .andExpect(jsonPath("$.statutEmail").doesNotExist());
        verify(smtp, never()).send(any(MimeMessage.class));
    }

    @Test
    void entrepriseSansEmailDeContact() throws Exception {
        long ent = entreprise(null);
        mvc.perform(post("/api/candidatures").with(etudiant).contentType(MediaType.APPLICATION_JSON)
                        .content(candidature(ent, ",\"envoyerParEmail\":true")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statutEmail").value("SANS_CONTACT"));
        verify(smtp, never()).send(any(MimeMessage.class));
    }

    @Test
    void serveurSmtpEnPanneLaCandidatureEstQuandMemeEnregistree() throws Exception {
        doThrow(new MailSendException("connexion refusée")).when(smtp).send(any(MimeMessage.class));
        long ent = entreprise("rh@societe.test");
        long id = idDe(mvc.perform(post("/api/candidatures").with(etudiant).contentType(MediaType.APPLICATION_JSON)
                        .content(candidature(ent, ",\"envoyerParEmail\":true")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statutEmail").value("ECHEC"))
                .andReturn().getResponse().getContentAsString());
        mvc.perform(get("/api/candidatures/" + id).with(etudiant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statutEmail").value("ECHEC"));
    }

    @Test
    void preferencesReserveesAuxEtudiantsEtValidees() throws Exception {
        mvc.perform(patch("/api/utilisateurs/moi/preferences").with(etudiant).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        RequestPostProcessor admin = jwt().authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"))
                .jwt(j -> j.subject("1f0a9c2e-5b7d-4e3a-8c61-2d4f6a8b0c1e").claim("email", "admin@jobtrack.local"));
        mvc.perform(patch("/api/utilisateurs/moi/preferences").with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"envoiAutomatique\":true}"))
                .andExpect(status().isForbidden());
    }

    // ---- Relances

    private long candidatureEnvoyee(long entrepriseId, LocalDate dateEnvoi, String extra) throws Exception {
        return creer("/api/candidatures", candidature(entrepriseId, extra).replace("2026-12-01", dateEnvoi.toString()));
    }

    @Test
    void relanceEnvoieUnRappelEtRepartLeDelai() throws Exception {
        long ent = entreprise("rh@societe.test");
        long cv = document("CV", "CV Awa 2026");
        long id = candidatureEnvoyee(ent, LocalDate.now().minusDays(15), ",\"cvId\":" + cv);
        mvc.perform(get("/api/candidatures/relances").with(etudiant)).andExpect(jsonPath("$[?(@.id == " + id + ")]").exists());

        mvc.perform(post("/api/candidatures/" + id + "/relance").with(etudiant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nbRelances").value(1))
                .andExpect(jsonPath("$.derniereRelance").isNotEmpty());

        ArgumentCaptor<MimeMessage> envoye = ArgumentCaptor.forClass(MimeMessage.class);
        verify(smtp).send(envoye.capture());
        MimeMessage m = envoye.getValue();
        m.saveChanges();
        assertThat(m.getSubject()).isEqualTo("Relance : candidature Développeur Java — Awa Diallo");
        assertThat(((Address[]) m.getRecipients(Message.RecipientType.TO))[0].toString()).isEqualTo("rh@societe.test");
        assertThat(m.getReplyTo()[0].toString()).isEqualTo(email);
        assertThat(partie(m, "text/html")).contains("Je me permets de revenir vers vous", "CV Awa 2026.pdf");
        assertThat(partie(m, "text/plain")).contains("Je me permets de revenir vers vous", "- CV Awa 2026.pdf");
        assertThat(piecesJointes(m)).containsExactly("CV Awa 2026.pdf");

        // Le délai repart : plus dans les relances à faire, et une deuxième relance tout de suite est refusée
        mvc.perform(get("/api/candidatures/relances").with(etudiant)).andExpect(jsonPath("$[?(@.id == " + id + ")]").doesNotExist());
        mvc.perform(post("/api/candidatures/" + id + "/relance").with(etudiant))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("Relance possible à partir du")));
    }

    @Test
    void relanceRefuseeTropTotSansContactOuStatutChange() throws Exception {
        long ent = entreprise("rh@societe.test");
        long recente = candidatureEnvoyee(ent, LocalDate.now().minusDays(3), "");
        mvc.perform(post("/api/candidatures/" + recente + "/relance").with(etudiant)).andExpect(status().isConflict());

        long sansContact = candidatureEnvoyee(entreprise(null), LocalDate.now().minusDays(15), "");
        mvc.perform(post("/api/candidatures/" + sansContact + "/relance").with(etudiant))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("pas d'adresse e-mail")));

        long refusee = candidatureEnvoyee(ent, LocalDate.now().minusDays(15), "");
        mvc.perform(patch("/api/candidatures/" + refusee + "/statut").with(etudiant).contentType(MediaType.APPLICATION_JSON)
                .content("{\"statut\":\"REFUSE\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/candidatures/" + refusee + "/relance").with(etudiant)).andExpect(status().isConflict());

        verify(smtp, never()).send(any(MimeMessage.class));
    }

    @Test
    void relanceEnEchecRienNestEnregistre() throws Exception {
        doThrow(new MailSendException("connexion refusée")).when(smtp).send(any(MimeMessage.class));
        long id = candidatureEnvoyee(entreprise("rh@societe.test"), LocalDate.now().minusDays(15), "");
        mvc.perform(post("/api/candidatures/" + id + "/relance").with(etudiant))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("n'a pas pu être envoyée")));
        mvc.perform(get("/api/candidatures/" + id).with(etudiant))
                .andExpect(jsonPath("$.nbRelances").value(0))
                .andExpect(jsonPath("$.derniereRelance").doesNotExist());
    }

    @Test
    void relanceReserveeAuProprietaire() throws Exception {
        long id = candidatureEnvoyee(entreprise("rh@societe.test"), LocalDate.now().minusDays(15), "");
        RequestPostProcessor autre = jwt().authorities(new SimpleGrantedAuthority("ROLE_ETUDIANT"))
                .jwt(j -> j.subject("autre-" + UUID.randomUUID()).claim("email", "autre@test.local"));
        mvc.perform(post("/api/candidatures/" + id + "/relance").with(autre)).andExpect(status().isNotFound());
        verify(smtp, never()).send(any(MimeMessage.class));
    }
}
