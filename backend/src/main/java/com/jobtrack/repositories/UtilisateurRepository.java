package com.jobtrack.repositories;

import com.jobtrack.models.Utilisateur;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    /** keycloakId = claim « sub » du jeton JWT. */
    Optional<Utilisateur> findByKeycloakId(String keycloakId);
}
