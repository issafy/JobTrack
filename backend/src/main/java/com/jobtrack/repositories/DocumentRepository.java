package com.jobtrack.repositories;

import com.jobtrack.models.Document;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Toujours filtrer par utilisateurId : un utilisateur ne voit que ses propres documents. */
public interface DocumentRepository extends JpaRepository<Document, Long> {

    /** Plus récents d'abord ; à date égale, le dernier ajouté d'abord. */
    List<Document> findByUtilisateurIdOrderByDateAjoutDescIdDesc(Long utilisateurId);

    Optional<Document> findByIdAndUtilisateurId(Long id, Long utilisateurId);

    /** Fiche étudiant (super admin). */
    long countByUtilisateurId(Long utilisateurId);
}
