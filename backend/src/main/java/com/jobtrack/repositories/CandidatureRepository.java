package com.jobtrack.repositories;

import com.jobtrack.models.Candidature;
import com.jobtrack.models.Statut;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * « @EntityGraph » : charge l'entreprise, le CV et la lettre dans la MÊME requête SQL que la candidature.
 * Sans cela, afficher une liste de 20 candidatures ferait 1 + 20 requêtes (le problème « N+1 »).
 */
public interface CandidatureRepository extends JpaRepository<Candidature, Long> {

    @EntityGraph(attributePaths = {"entreprise", "cv", "lettre"})
    Optional<Candidature> findByIdAndUtilisateurId(Long id, Long utilisateurId);

    /**
     * Liste filtrée : chaque filtre est facultatif (null = pas de filtre).
     * Correspond à GET /api/candidatures?statut=&entrepriseId=&q=
     */
    @EntityGraph(attributePaths = {"entreprise", "cv", "lettre"})
    @Query("""
            select c from Candidature c
            where c.utilisateur.id = :utilisateurId
              and (:statut is null or c.statut = :statut)
              and (:entrepriseId is null or c.entreprise.id = :entrepriseId)
              and (:q is null or lower(c.poste) like lower(concat('%', :q, '%')))
            """)
    Page<Candidature> rechercher(
            @Param("utilisateurId") Long utilisateurId,
            @Param("statut") Statut statut,
            @Param("entrepriseId") Long entrepriseId,
            @Param("q") String q,
            Pageable pageable);

    /**
     * Relances : candidatures « envoyées » sans nouvelle depuis 10 jours, comptés depuis la date d'envoi
     * ou, si elle a déjà été relancée, depuis la dernière relance (limite = aujourd'hui moins 10 jours).
     */
    @EntityGraph(attributePaths = {"entreprise", "cv", "lettre"})
    @Query("""
            select c from Candidature c
            where c.utilisateur.id = :utilisateurId and c.statut = com.jobtrack.models.Statut.ENVOYE
              and c.dateEnvoi <= :limite
              and (c.derniereRelance is null or c.derniereRelance < :debutJourSuivantLimite)
            order by c.dateEnvoi asc
            """)
    List<Candidature> aRelancer(
            @Param("utilisateurId") Long utilisateurId,
            @Param("limite") LocalDate limite,
            @Param("debutJourSuivantLimite") java.time.LocalDateTime debutJourSuivantLimite);

    /** Règle : une entreprise liée à des candidatures ne peut pas être supprimée. */
    boolean existsByEntrepriseId(Long entrepriseId);

    // ---- Statistiques
    long countByUtilisateurId(Long utilisateurId);

    long countByUtilisateurIdAndStatut(Long utilisateurId, Statut statut);

    /** Statistiques globales (super admin). */
    long countByStatut(Statut statut);

    /** Envois par mois : chaque ligne = {année, mois, nombre}, du plus ancien au plus récent. */
    @Query("""
            select year(c.dateEnvoi), month(c.dateEnvoi), count(c)
            from Candidature c
            where c.utilisateur.id = :utilisateurId
            group by year(c.dateEnvoi), month(c.dateEnvoi)
            order by year(c.dateEnvoi), month(c.dateEnvoi)
            """)
    List<Object[]> compterEnvoisParMois(@Param("utilisateurId") Long utilisateurId);

    // ---- Suppression d'un document : on le détache des candidatures qui l'utilisent
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Candidature c set c.cv = null where c.cv.id = :documentId")
    int detacherCv(@Param("documentId") Long documentId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Candidature c set c.lettre = null where c.lettre.id = :documentId")
    int detacherLettre(@Param("documentId") Long documentId);
}
