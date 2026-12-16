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
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import java.nio.charset.StandardCharsets;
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
}
