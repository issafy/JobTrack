package com.jobtrack.dto;

import com.jobtrack.models.TypeCandidature;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Création ou modification d'une candidature. Le statut se change via PATCH /statut.
 * envoyerParEmail (création uniquement) : true/false force l'envoi à l'entreprise pour cette candidature ;
 * absent = préférence de l'utilisateur (envoiAutomatique). Ignoré en modification.
 */
public record CandidatureRequest(
        @NotBlank(message = "Le poste est obligatoire.") @Size(max = 150, message = "150 caractères maximum.") String poste,
        @NotNull(message = "Le type (STAGE ou EMPLOI) est obligatoire.") TypeCandidature type,
        @NotNull(message = "La date d'envoi est obligatoire.")
        @PastOrPresent(message = "La date d'envoi ne peut pas être dans le futur.") LocalDate dateEnvoi,
        @Size(max = 100, message = "100 caractères maximum.") String source,
        @Size(max = 5000, message = "5000 caractères maximum.") String notes,
        @NotNull(message = "L'entreprise est obligatoire.") Long entrepriseId,
        Long cvId,
        Long lettreId,
        Boolean envoyerParEmail) {}
