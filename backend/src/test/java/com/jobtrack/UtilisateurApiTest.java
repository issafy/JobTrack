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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("h2")
class UtilisateurApiTest {

    @Autowired
    private WebApplicationContext contexte;

    private MockMvc mvc;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte).apply(springSecurity()).build();
    }

    @Test
    void premierAppelCreeLeProfilPuisLeSynchronise() throws Exception {
        mvc.perform(get("/api/utilisateurs/moi").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ETUDIANT")).jwt(j -> j.subject("kc-profil")
                        .claim("email", "ada@exemple.fr").claim("given_name", "Ada").claim("family_name", "Lovelace"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ada@exemple.fr"))
                .andExpect(jsonPath("$.prenom").value("Ada"))
                .andExpect(jsonPath("$.nom").value("Lovelace"))
                .andExpect(jsonPath("$.role").value("ETUDIANT"));

        // Nom modifié dans Keycloak : le profil local suit le jeton
        mvc.perform(get("/api/utilisateurs/moi").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ETUDIANT")).jwt(j -> j.subject("kc-profil")
                        .claim("email", "ada@exemple.fr").claim("given_name", "Ada").claim("family_name", "King"))))
                .andExpect(jsonPath("$.nom").value("King"));
    }

    @Test
    void sansJetonRenvoie401() throws Exception {
        mvc.perform(get("/api/utilisateurs/moi")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}
