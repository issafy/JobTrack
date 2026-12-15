package com.jobtrack.repositories;

import com.jobtrack.models.Entretien;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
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

    @EntityGraph(attributePaths = {"candidature", "candidature.entreprise"})
    Optional<Entretien> findByIdAndCandidatureUtilisateurId(Long id, Long utilisateurId);

    /**
     * Calendrier et fiche candidature : chaque filtre est facultatif (null = pas de filtre).
     * debut inclus, fin exclue ; ex. le mois de décembre = [01/12 00:00, 01/01 00:00).
     */
    @EntityGraph(attributePaths = {"candidature", "candidature.entreprise"})
    @Query("""
            select e from Entretien e
            where e.candidature.utilisateur.id = :utilisateurId
              and (:candidatureId is null or e.candidature.id = :candidatureId)
              and (:debut is null or e.dateHeure >= :debut)
              and (:fin is null or e.dateHeure < :fin)
            order by e.dateHeure
            """)
    List<Entretien> rechercher(
            @Param("utilisateurId") Long utilisateurId,
            @Param("candidatureId") Long candidatureId,
            @Param("debut") LocalDateTime debut,
            @Param("fin") LocalDateTime fin);

    /** Statistiques globales (super admin) : candidatures ayant au moins un entretien, tous étudiants confondus. */
    @Query("select count(distinct e.candidature.id) from Entretien e")
    long compterToutesCandidaturesAvecEntretien();
}
