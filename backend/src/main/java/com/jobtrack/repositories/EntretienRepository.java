package com.jobtrack.repositories;

import com.jobtrack.models.Entretien;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EntretienRepository extends JpaRepository<Entretien, Long> {

    /** Taux d'entretien : nombre de candidatures de l'utilisateur ayant AU MOINS un entretien. */
    @Query("""
            select count(distinct e.candidature.id)
            from Entretien e
            where e.candidature.utilisateur.id = :utilisateurId
            """)
    long compterCandidaturesAvecEntretien(@Param("utilisateurId") Long utilisateurId);
}
