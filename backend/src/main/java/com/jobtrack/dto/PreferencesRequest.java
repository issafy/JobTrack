package com.jobtrack.dto;

import jakarta.validation.constraints.NotNull;

/** PATCH /api/utilisateurs/moi/preferences */
public record PreferencesRequest(
        @NotNull(message = "envoiAutomatique (true ou false) est obligatoire.") Boolean envoiAutomatique) {}
