package com.jobtrack.services;

import com.jobtrack.dto.JetonsResponse;
import com.jobtrack.exceptions.AuthentificationException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Dialogue avec Keycloak pour le flux « Authorization Code + PKCE » :
 * construit les URL des pages Keycloak, puis échange le code contre les jetons.
 * Le mot de passe n'est jamais vu par l'API : il est saisi sur la page Keycloak.
 */
@Service
public class AuthKeycloakService {

    private static final SecureRandom ALEATOIRE = new SecureRandom();
    private static final Base64.Encoder BASE64_URL = Base64.getUrlEncoder().withoutPadding();

    /** Adresse vue par le navigateur (pages de connexion, déconnexion). */
    private final String urlRealm;
    /** Adresse vue par l'API (échange de code, rafraîchissement) : différente derrière Docker Compose. */
    private final String urlRealmInterne;
    private final String clientId;
    private final String clientSecret;
    private final String callbackUrl;
    private final RestClient http = RestClient.create();

    public AuthKeycloakService(
            @Value("${app.auth.keycloak-url}") String keycloakUrl,
            @Value("${app.auth.keycloak-internal-url}") String keycloakUrlInterne,
            @Value("${app.auth.realm}") String realm,
            @Value("${app.auth.client-id}") String clientId,
            @Value("${app.auth.client-secret}") String clientSecret,
            @Value("${app.auth.callback-url}") String callbackUrl) {
        this.urlRealm = keycloakUrl + "/realms/" + realm + "/protocol/openid-connect";
        this.urlRealmInterne = keycloakUrlInterne + "/realms/" + realm + "/protocol/openid-connect";
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.callbackUrl = callbackUrl;
    }

    /** Valeur aléatoire : sert de « state » (anti-CSRF) et de « code_verifier » (PKCE). */
    public String aleatoire() {
        byte[] octets = new byte[32];
        ALEATOIRE.nextBytes(octets);
        return BASE64_URL.encodeToString(octets);
    }

    /** Page de connexion Keycloak, ou page d'inscription si inscription = true. */
    public String urlPageKeycloak(boolean inscription, String state, String codeVerifier) {
        return urlPageKeycloak(inscription, null, state, codeVerifier);
    }

    /**
     * Page Keycloak ; avec action (ex. UPDATE_PASSWORD), une « action initiée par l'application » :
     * Keycloak authentifie si besoin, affiche SA page (le mot de passe n'est jamais vu par l'API ni par
     * Angular), puis revient sur le callback habituel avec kc_action_status=success|cancelled|error.
     */
    public String urlPageKeycloak(boolean inscription, String action, String state, String codeVerifier) {
        UriComponentsBuilder url = UriComponentsBuilder.fromUriString(urlRealm + (inscription ? "/registrations" : "/auth"));
        if (action != null) {
            url.queryParam("kc_action", action);
        }
        return url
                .queryParam("client_id", clientId)
                .queryParam("response_type", "code")
                .queryParam("scope", "openid profile email")
                .queryParam("redirect_uri", callbackUrl)
                .queryParam("state", state)
                .queryParam("code_challenge", challenge(codeVerifier))
                .queryParam("code_challenge_method", "S256")
                .queryParam("ui_locales", "fr")
                .encode()
                .build()
                .toUriString();
    }

    /** Fin de session Keycloak, puis retour vers retourUrl. */
    public String urlDeconnexion(String idToken, String retourUrl) {
        UriComponentsBuilder url = UriComponentsBuilder.fromUriString(urlRealm + "/logout")
                .queryParam("client_id", clientId)
                .queryParam("post_logout_redirect_uri", retourUrl);
        if (idToken != null && !idToken.isBlank()) {
            url.queryParam("id_token_hint", idToken);
        }
        return url.encode().build().toUriString();
    }

    public JetonsResponse echangerCode(String code, String codeVerifier) {
        MultiValueMap<String, String> formulaire = formulaireClient("authorization_code");
        formulaire.add("code", code);
        formulaire.add("redirect_uri", callbackUrl);
        formulaire.add("code_verifier", codeVerifier);
        return demanderJetons(formulaire, "La connexion a échoué ou a expiré. Veuillez réessayer.");
    }

    public JetonsResponse rafraichir(String refreshToken) {
        MultiValueMap<String, String> formulaire = formulaireClient("refresh_token");
        formulaire.add("refresh_token", refreshToken);
        return demanderJetons(formulaire, "Session expirée : veuillez vous reconnecter.");
    }

    private MultiValueMap<String, String> formulaireClient(String grantType) {
        MultiValueMap<String, String> formulaire = new LinkedMultiValueMap<>();
        formulaire.add("grant_type", grantType);
        formulaire.add("client_id", clientId);
        formulaire.add("client_secret", clientSecret);
        return formulaire;
    }

    @SuppressWarnings("unchecked")
    private JetonsResponse demanderJetons(MultiValueMap<String, String> formulaire, String messageErreur) {
        Map<String, Object> reponse;
        try {
            reponse = http.post()
                    .uri(urlRealmInterne + "/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(formulaire)
                    .retrieve()
                    .body(Map.class);
        } catch (RestClientResponseException refus) {
            throw new AuthentificationException(messageErreur);
        } catch (ResourceAccessException injoignable) {
            throw new AuthentificationException("Service de connexion indisponible. Réessayez dans un instant.");
        }
        if (reponse == null || reponse.get("access_token") == null) {
            throw new AuthentificationException(messageErreur);
        }
        return new JetonsResponse(
                (String) reponse.get("access_token"),
                (String) reponse.get("refresh_token"),
                (String) reponse.get("id_token"),
                nombre(reponse.get("expires_in")),
                nombre(reponse.get("refresh_expires_in")));
    }

    private static long nombre(Object valeur) {
        return valeur instanceof Number n ? n.longValue() : 0;
    }

    private static String challenge(String codeVerifier) {
        try {
            byte[] empreinte = MessageDigest.getInstance("SHA-256")
                    .digest(codeVerifier.getBytes(StandardCharsets.US_ASCII));
            return BASE64_URL.encodeToString(empreinte);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
