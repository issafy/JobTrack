package com.jobtrack.dto;

/**
 * Jetons Keycloak renvoyés au frontend.
 * accessToken : à envoyer à chaque appel (Authorization: Bearer …), durée expiresIn secondes.
 * refreshToken : pour obtenir de nouveaux jetons via POST /api/auth/refresh.
 * idToken : à passer à GET /api/auth/logout pour fermer la session Keycloak.
 */
public record JetonsResponse(
        String accessToken, String refreshToken, String idToken, long expiresIn, long refreshExpiresIn) {}
