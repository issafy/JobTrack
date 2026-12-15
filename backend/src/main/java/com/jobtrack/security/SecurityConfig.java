package com.jobtrack.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.SecurityFilterChain;

import java.nio.charset.StandardCharsets;

/**
 * L'API est un « OAuth2 Resource Server » : Keycloak émet les jetons JWT (inscription, connexion,
 * mots de passe), Spring vérifie seulement leur signature et leur émetteur (issuer-uri).
 *
 * Publics : connexion/inscription (/api/auth/**), Swagger, la console H2 et la page d'erreur.
 * Tout le reste exige un jeton.
 *
 * Droits : rôle lu en base (voir RolesDepuisBase), vérifié par @PreAuthorize sur chaque endpoint.
 * ETUDIANT → /api/entreprises, /candidatures, /documents, /entretiens, /statistiques ;
 * SUPER_ADMIN → /api/admin/** ; les deux → /api/utilisateurs/moi.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, RolesDepuisBase roles) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults()) // règles dans config/CorsConfig
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h.frameOptions(f -> f.sameOrigin())) // console H2 (iframes)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(roles))
                        .authenticationEntryPoint(nonAuthentifie())
                        .accessDeniedHandler(interdit()))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(nonAuthentifie())
                        .accessDeniedHandler(interdit()))
                .build();
    }

    /** 401 au même format JSON que les autres erreurs (ErreurApi). */
    private static AuthenticationEntryPoint nonAuthentifie() {
        return (requete, reponse, exception) -> ecrire(reponse, HttpStatus.UNAUTHORIZED,
                "Authentification requise : jeton absent, invalide ou expiré.");
    }

    /** 403 : connecté, mais le rôle ne donne pas accès à cet endpoint (refus de @PreAuthorize). */
    private static AccessDeniedHandler interdit() {
        return (requete, reponse, exception) -> ecrire(reponse, HttpStatus.FORBIDDEN,
                "Accès refusé : votre rôle ne permet pas cette action.");
    }

    private static void ecrire(jakarta.servlet.http.HttpServletResponse reponse, HttpStatus statut, String message)
            throws java.io.IOException {
        reponse.setStatus(statut.value());
        reponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
        reponse.setCharacterEncoding(StandardCharsets.UTF_8.name());
        reponse.getWriter().write("{\"status\":" + statut.value() + ",\"message\":\"" + message + "\",\"details\":[]}");
    }
}
