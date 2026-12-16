package com.jobtrack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jobtrack.dto.JetonsResponse;
import com.jobtrack.services.AuthKeycloakService;
import jakarta.servlet.http.Cookie;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Définir / changer son mot de passe : redirection vers la page Keycloak (kc_action=UPDATE_PASSWORD),
 * sans que le mot de passe passe par l'API, puis retour sur la page Paramètres avec le résultat.
 */
@SpringBootTest(properties = "app.auth.keycloak-url=http://127.0.0.1:1")
@ActiveProfiles("h2")
class AuthMotDePasseApiTest {

    @Autowired
    private WebApplicationContext contexte;

    @MockitoSpyBean
    private AuthKeycloakService keycloak;

    private MockMvc mvc;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte).apply(springSecurity()).build();
    }

    @Test
    void redirigeVersLActionKeycloakUpdatePassword() throws Exception {
        MockHttpServletResponse r = mvc.perform(get("/api/auth/mot-de-passe"))
                .andExpect(status().isFound()).andReturn().getResponse();
        String url = URLDecoder.decode(r.getRedirectedUrl(), StandardCharsets.UTF_8);

        assertThat(url).startsWith("http://127.0.0.1:1/realms/jobtrack/protocol/openid-connect/auth?")
                .contains("kc_action=UPDATE_PASSWORD", "code_challenge_method=S256", "client_id=jobtrack-backend");
        String[] cookie = r.getCookie("jobtrack_auth").getValue().split("\\.");
        assertThat(cookie).hasSize(3);
        assertThat(cookie[2]).isEqualTo("mdp");
        assertThat(url).contains("state=" + cookie[0]).doesNotContain(cookie[1]);
    }

    @Test
    void retourDeKeycloakRevientSurParametresAvecLeResultat() throws Exception {
        doReturn(new JetonsResponse("acces", "rafraichir", "id", 300, 1800))
                .when(keycloak).echangerCode(eq("le-code"), anyString());

        for (String statut : new String[] {"success", "cancelled", "error", "<script>"}) {
            String url = mvc.perform(get("/api/auth/callback")
                            .param("code", "le-code").param("state", "s1").param("kc_action_status", statut)
                            .cookie(new Cookie("jobtrack_auth", "s1.verifier.mdp")))
                    .andExpect(status().isFound()).andReturn().getResponse().getRedirectedUrl();
            String attendu = statut.equals("<script>") ? "error" : statut; // valeur inconnue : jamais recopiée
            assertThat(url).startsWith("http://localhost/auth/callback#accessToken=acces&")
                    .endsWith("&retour=parametres&motDePasse=" + attendu);
        }
    }

    @Test
    void connexionOrdinaireSansRetourParametres() throws Exception {
        doReturn(new JetonsResponse("acces", "rafraichir", "id", 300, 1800))
                .when(keycloak).echangerCode(eq("le-code"), anyString());
        String url = mvc.perform(get("/api/auth/callback").param("code", "le-code").param("state", "s1")
                        .param("kc_action_status", "success")
                        .cookie(new Cookie("jobtrack_auth", "s1.verifier")))
                .andExpect(status().isFound()).andReturn().getResponse().getRedirectedUrl();
        assertThat(url).doesNotContain("retour=", "motDePasse=");
    }
}
