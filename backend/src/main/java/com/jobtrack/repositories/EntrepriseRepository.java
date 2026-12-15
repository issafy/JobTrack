package com.jobtrack.repositories;

import com.jobtrack.models.Entreprise;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Toujours filtrer par utilisateurId : un étudiant ne voit que ses propres entreprises. */
public interface EntrepriseRepository extends JpaRepository<Entreprise, Long> {

    Optional<Entreprise> findByIdAndUtilisateurId(Long id, Long utilisateurId);

    /** GET /api/entreprises?q= : recherche facultative sur le nom, le secteur ou la ville. */
    @Query("""
            select e from Entreprise e
            where e.utilisateur.id = :utilisateurId
              and (:q is null
                   or lower(e.nom) like lower(concat('%', :q, '%'))
                   or lower(e.secteur) like lower(concat('%', :q, '%'))
                   or lower(e.ville) like lower(concat('%', :q, '%')))
            """)
    Page<Entreprise> rechercher(@Param("utilisateurId") Long utilisateurId, @Param("q") String q, Pageable pageable);

    /** Fiche étudiant (super admin). */
    long countByUtilisateurId(Long utilisateurId);
}
