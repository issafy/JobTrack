package com.jobtrack.dto;

import com.jobtrack.models.ModeEntretien;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/** Création ou modification d'un entretien, ex. dateHeure « 2026-12-20T14:30:00 ». */
public record EntretienRequest(
        @NotNull(message = "La candidature est obligatoire.") Long candidatureId,
        @NotNull(message = "La date et l'heure sont obligatoires.") LocalDateTime dateHeure,
        @NotNull(message = "Le mode (PRESENTIEL, VISIO ou TELEPHONE) est obligatoire.") ModeEntretien mode,
        @Size(max = 255, message = "255 caractères maximum.") String lieuOuLien,
        @Size(max = 5000, message = "5000 caractères maximum.") String notes) {}
