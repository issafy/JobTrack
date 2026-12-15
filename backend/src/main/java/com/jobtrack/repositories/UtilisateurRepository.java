package com.jobtrack.repositories;

import com.jobtrack.dto.EtudiantResponse;
import com.jobtrack.models.Role;
import com.jobtrack.models.Utilisateur;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    /** keycloakId = claim « sub » du jeton JWT. */
    Optional<Utilisateur> findByKeycloakId(String keycloakId);

    Optional<Utilisateur> findByIdAndRole(Long id, Role role);

    long countByRole(Role role);

    /** GET /api/admin/etudiants?q= : recherche facultative sur l'email, le nom ou le prénom. */
    @Query(value = """
            select new com.jobtrack.dto.EtudiantResponse(
                u.id, u.email, u.nom, u.prenom,
                (select count(c) from Candidature c where c.utilisateur = u))
            from Utilisateur u
            where u.role = com.jobtrack.models.Role.ETUDIANT
              and (:q is null
                   or lower(u.email) like lower(concat('%', :q, '%'))
                   or lower(u.nom) like lower(concat('%', :q, '%'))
                   or lower(u.prenom) like lower(concat('%', :q, '%')))
            """,
            countQuery = """
            select count(u) from Utilisateur u
            where u.role = com.jobtrack.models.Role.ETUDIANT
              and (:q is null
                   or lower(u.email) like lower(concat('%', :q, '%'))
                   or lower(u.nom) like lower(concat('%', :q, '%'))
                   or lower(u.prenom) like lower(concat('%', :q, '%')))
            """)
    Page<EtudiantResponse> rechercherEtudiants(@Param("q") String q, Pageable pageable);
}
