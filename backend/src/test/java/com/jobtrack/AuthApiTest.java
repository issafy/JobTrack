package com.jobtrack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Redirections vers Keycloak (l'échange réel du code est testé contre un Keycloak lancé). */
@SpringBootTest(properties = "app.auth.keycloak-url=http://127.0.0.1:1") // aucun Keycloak joignable
@ActiveProfiles("h2")
class AuthApiTest {

    @Autowired
    private WebApplicationContext contexte;

    private MockMvc mvc;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte).apply(springSecurity()).build();
    }

    @Test
    void loginRedirigeVersKeycloakAvecPkceEtState() throws Exception {
        MockHttpServletResponse r = mvc.perform(get("/api/auth/login"))
                .andExpect(status().isFound()).andReturn().getResponse();
        String url = URLDecoder.decode(r.getRedirectedUrl(), StandardCharsets.UTF_8);

        assertThat(url).startsWith("http://127.0.0.1:1/realms/jobtrack/protocol/openid-connect/auth?")
                .contains("client_id=jobtrack-backend", "response_type=code", "code_challenge_method=S256",
                        "redirect_uri=http://localhost:8080/api/auth/callback");
        Cookie cookie = r.getCookie("jobtrack_auth");
        assertThat(cookie).isNotNull();
        assertThat(cookie.isHttpOnly()).isTrue();
        String state = cookie.getValue().split("\\.")[0];
        assertThat(url).contains("state=" + state);
        assertThat(url).doesNotContain(cookie.getValue().split("\\.")[1]); // le verifier ne quitte jamais l'API
    }

    @Test
    void registerRedirigeVersLaPageDInscription() throws Exception {
        String url = mvc.perform(get("/api/auth/register")).andExpect(status().isFound())
                .andReturn().getResponse().getRedirectedUrl();
        assertThat(url).contains("/protocol/openid-connect/registrations?");
    }

    @Test
    void callbackRefuseUnStateQuiNeCorrespondPas() throws Exception {
        String url = mvc.perform(get("/api/auth/callback?code=abc&state=pirate")
                        .cookie(new Cookie("jobtrack_auth", "attendu.verifier")))
                .andExpect(status().isFound()).andReturn().getResponse().getRedirectedUrl();
        assertThat(url).startsWith("http://localhost:4200/connexion?erreur=");
    }

    @Test
    void callbackSansCookieOuAvecErreurKeycloak() throws Exception {
        assertThat(mvc.perform(get("/api/auth/callback?code=abc&state=s")).andReturn().getResponse()
                .getRedirectedUrl()).startsWith("http://localhost:4200/connexion?erreur=");
        assertThat(mvc.perform(get("/api/auth/callback?error=access_denied")).andReturn().getResponse()
                .getRedirectedUrl()).startsWith("http://localhost:4200/connexion?erreur=");
    }

    @Test
    void callbackKeycloakInjoignableRenvoieVersLaConnexion() throws Exception {
        String url = mvc.perform(get("/api/auth/callback?code=abc&state=s").cookie(new Cookie("jobtrack_auth", "s.v")))
                .andReturn().getResponse().getRedirectedUrl();
        assertThat(url).startsWith("http://localhost:4200/connexion?erreur=");
    }

    @Test
    void logoutRedirigeVersLaFinDeSessionKeycloak() throws Exception {
        String url = URLDecoder.decode(mvc.perform(get("/api/auth/logout?idToken=xyz"))
                .andExpect(status().isFound()).andReturn().getResponse().getRedirectedUrl(), StandardCharsets.UTF_8);
        assertThat(url).contains("/protocol/openid-connect/logout?", "id_token_hint=xyz",
                "post_logout_redirect_uri=http://localhost:4200/");
    }

    @Test
    void refreshValideLeCorps() throws Exception {
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}
