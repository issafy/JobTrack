package com.jobtrack.controllers;

import com.jobtrack.dto.JetonsResponse;
import com.jobtrack.dto.RafraichirRequest;
import com.jobtrack.exceptions.AuthentificationException;
import com.jobtrack.services.AuthKeycloakService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Connexion et inscription par redirection vers les pages Keycloak (thème JobTrack).
 *
 * <ol>
 *   <li>Le frontend ouvre GET /api/auth/login (ou /register) : l'API redirige vers Keycloak.</li>
 *   <li>L'utilisateur saisit ses identifiants SUR Keycloak ; l'API ne voit jamais le mot de passe.</li>
 *   <li>Keycloak renvoie vers GET /api/auth/callback avec un code, que l'API échange contre les jetons.</li>
 *   <li>L'API redirige vers {frontend}/auth/callback#accessToken=…&refreshToken=…&idToken=…&expiresIn=…</li>
 * </ol>
 * En cas d'échec : redirection vers {frontend}/connexion?erreur=…
 *
 * GET /api/auth/mot-de-passe suit le même chemin avec kc_action=UPDATE_PASSWORD : définir (comptes GitHub,
 * sans mot de passe) ou changer son mot de passe SUR Keycloak, puis retour sur la page Paramètres.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** Cookie temporaire qui relie l'aller (login) et le retour (callback) : « state.codeVerifier[.retour] ». */
    static final String COOKIE = "jobtrack_auth";
    private static final Duration DUREE_COOKIE = Duration.ofMinutes(10);
    /** Marqueur de retour (3e partie du cookie) : revenir sur la page Paramètres après l'action mot de passe. */
    private static final String RETOUR_MOT_DE_PASSE = "mdp";

    private final AuthKeycloakService keycloak;
    private final String frontendUrl;

    public AuthController(AuthKeycloakService keycloak, @Value("${app.frontend-url}") String frontendUrl) {
        this.keycloak = keycloak;
        this.frontendUrl = frontendUrl;
    }

    /** Redirige vers la page de connexion Keycloak. */
    @PreAuthorize("permitAll()")
    @GetMapping("/login")
    public ResponseEntity<Void> connexion(HttpServletRequest requete) {
        return versKeycloak(false, requete);
    }

    /** Redirige vers la page d'inscription Keycloak. */
    @PreAuthorize("permitAll()")
    @GetMapping("/register")
    public ResponseEntity<Void> inscription(HttpServletRequest requete) {
        return versKeycloak(true, requete);
    }

    /**
     * Définir ou changer son mot de passe, sur la page Keycloak (action UPDATE_PASSWORD). Ouvert par une
     * navigation complète depuis Paramètres ; Keycloak demande de se reconnecter si la session est ancienne.
     */
    @PreAuthorize("permitAll()")
    @GetMapping("/mot-de-passe")
    public ResponseEntity<Void> motDePasse(HttpServletRequest requete) {
        String state = keycloak.aleatoire();
        String codeVerifier = keycloak.aleatoire();
        HttpHeaders entetes = new HttpHeaders();
        entetes.add(HttpHeaders.SET_COOKIE,
                cookie(requete, state + "." + codeVerifier + "." + RETOUR_MOT_DE_PASSE, DUREE_COOKIE));
        return redirection(keycloak.urlPageKeycloak(false, "UPDATE_PASSWORD", state, codeVerifier), entetes);
    }

    /** Retour de Keycloak : vérifie le state, échange le code, renvoie les jetons au frontend. */
    @PreAuthorize("permitAll()")
    @GetMapping("/callback")
    public ResponseEntity<Void> retour(
            @RequestParam(name = "code", required = false) String code,
            @RequestParam(name = "state", required = false) String state,
            @RequestParam(name = "error", required = false) String erreur,
            @RequestParam(name = "kc_action_status", required = false) String statutAction,
            @CookieValue(name = COOKIE, required = false) String cookie,
            HttpServletRequest requete) {
        HttpHeaders entetes = new HttpHeaders();
        entetes.add(HttpHeaders.SET_COOKIE, cookie(requete, "", Duration.ZERO));

        if (erreur != null) {
            return redirection(versConnexion("Connexion annulée ou refusée par Keycloak."), entetes);
        }
        String[] attendu = cookie == null ? new String[0] : cookie.split("\\.", 3);
        if (code == null || state == null || attendu.length < 2 || !attendu[0].equals(state)) {
            return redirection(versConnexion("Session de connexion expirée ou invalide. Veuillez réessayer."), entetes);
        }
        try {
            JetonsResponse jetons = keycloak.echangerCode(code, attendu[1]);
            String fragment = "accessToken=" + jetons.accessToken()
                    + "&refreshToken=" + jetons.refreshToken()
                    + "&idToken=" + jetons.idToken()
                    + "&expiresIn=" + jetons.expiresIn();
            if (attendu.length == 3 && RETOUR_MOT_DE_PASSE.equals(attendu[2])) {
                // Le frontend revient sur Paramètres et affiche le résultat (success, cancelled ou error)
                fragment += "&retour=parametres&motDePasse=" + statutValide(statutAction);
            }
            // Fragment (#…) : jamais envoyé à un serveur, ni écrit dans les journaux HTTP.
            return redirection(frontendUrl + "/auth/callback#" + fragment, entetes);
        } catch (AuthentificationException e) {
            return redirection(versConnexion(e.getMessage()), entetes);
        }
    }

    /** Nouveaux jetons à partir du refreshToken (le client Keycloak de l'API a besoin de son secret). */
    @PreAuthorize("permitAll()")
    @PostMapping("/refresh")
    public JetonsResponse rafraichir(@Valid @RequestBody RafraichirRequest demande) {
        return keycloak.rafraichir(demande.refreshToken());
    }

    /** Ferme la session Keycloak puis revient sur la page d'accueil du frontend. */
    @PreAuthorize("permitAll()")
    @GetMapping("/logout")
    public ResponseEntity<Void> deconnexion(@RequestParam(name = "idToken", required = false) String idToken) {
        return redirection(keycloak.urlDeconnexion(idToken, frontendUrl + "/"), new HttpHeaders());
    }

    private ResponseEntity<Void> versKeycloak(boolean inscription, HttpServletRequest requete) {
        String state = keycloak.aleatoire();
        String codeVerifier = keycloak.aleatoire();
        HttpHeaders entetes = new HttpHeaders();
        entetes.add(HttpHeaders.SET_COOKIE, cookie(requete, state + "." + codeVerifier, DUREE_COOKIE));
        return redirection(keycloak.urlPageKeycloak(inscription, state, codeVerifier), entetes);
    }

    private static String statutValide(String statut) {
        return "success".equals(statut) || "cancelled".equals(statut) ? statut : "error";
    }

    private String versConnexion(String message) {
        return UriComponentsBuilder.fromUriString(frontendUrl + "/connexion")
                .queryParam("erreur", message).encode().build().toUriString();
    }

    private static String cookie(HttpServletRequest requete, String valeur, Duration duree) {
        return ResponseCookie.from(COOKIE, valeur)
                .httpOnly(true)
                .secure(requete.isSecure())
                .sameSite("Lax") // envoyé lors du retour de Keycloak (navigation de premier niveau)
                .path("/api/auth")
                .maxAge(duree)
                .build()
                .toString();
    }

    private static ResponseEntity<Void> redirection(String url, HttpHeaders entetes) {
        entetes.setLocation(URI.create(url));
        return new ResponseEntity<>(entetes, HttpStatus.FOUND);
    }
}
