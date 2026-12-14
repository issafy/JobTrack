package com.jobtrack.dto;

import com.jobtrack.models.Statut;
import jakarta.validation.constraints.NotNull;

/** Corps de PATCH /api/candidatures/{id}/statut, ex. { "statut": "ACCEPTE" }. */
public record StatutRequest(@NotNull(message = "Le statut est obligatoire.") Statut statut) {}
