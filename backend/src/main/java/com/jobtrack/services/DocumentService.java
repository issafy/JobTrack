package com.jobtrack.services;

import com.jobtrack.dto.DocumentResponse;
import com.jobtrack.exceptions.FichierInvalideException;
import com.jobtrack.exceptions.RessourceIntrouvableException;
import com.jobtrack.models.Document;
import com.jobtrack.models.TypeDocument;
import com.jobtrack.repositories.CandidatureRepository;
import com.jobtrack.repositories.DocumentRepository;
import com.jobtrack.repositories.UtilisateurRepository;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class DocumentService {

    /** Règle métier : 5 Mo maximum. */
    static final long TAILLE_MAX = 5L * 1024 * 1024;

    private static final byte[] SIGNATURE_PDF = "%PDF-".getBytes(java.nio.charset.StandardCharsets.US_ASCII);

    /** Ce que le service renvoie pour un téléchargement : le fichier et le nom à proposer. */
    public record Telechargement(Resource fichier, String nom) {}

    private final DocumentRepository documents;
    private final CandidatureRepository candidatures;
    private final UtilisateurRepository utilisateurs;
    private final StockageFichierService stockage;

    @Transactional(readOnly = true)
    public List<DocumentResponse> lister(Long utilisateurId, TypeDocument type) {
        return documents.findByUtilisateurIdOrderByDateAjoutDescIdDesc(utilisateurId).stream()
                .filter(d -> type == null || d.getType() == type)
                .map(DocumentResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse trouver(Long utilisateurId, Long id) {
        return DocumentResponse.de(charger(utilisateurId, id));
    }

    @Transactional
    public DocumentResponse ajouter(Long utilisateurId, MultipartFile fichier, TypeDocument type, String nom) {
        verifier(fichier);

        String chemin;
        try (InputStream contenu = fichier.getInputStream()) {
            chemin = stockage.enregistrer(utilisateurId, contenu);
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture du fichier envoyé impossible.", e);
        }

        try {
            Document document = new Document();
            document.setNom(nomAffiche(nom, fichier.getOriginalFilename()));
            document.setType(type);
            document.setCheminFichier(chemin);
            document.setDateAjout(LocalDate.now());
            document.setTaille(fichier.getSize());
            document.setUtilisateur(utilisateurs.getReferenceById(utilisateurId));
            return DocumentResponse.de(documents.save(document));
        } catch (RuntimeException e) {
            stockage.supprimer(chemin); // la base a refusé : on ne laisse pas un fichier orphelin
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public Telechargement telecharger(Long utilisateurId, Long id) {
        Document document = charger(utilisateurId, id);
        return new Telechargement(stockage.lire(document.getCheminFichier()), document.getNom());
    }

    /** Détache le document des candidatures qui l'utilisent, puis le supprime (base + disque). */
    @Transactional
    public void supprimer(Long utilisateurId, Long id) {
        Document document = charger(utilisateurId, id);
        candidatures.detacherCv(id);
        candidatures.detacherLettre(id);
        documents.delete(document);

        String chemin = document.getCheminFichier();
        // Le fichier n'est effacé qu'une fois la suppression en base VALIDÉE (commit).
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                stockage.supprimer(chemin);
            }
        });
    }

    private Document charger(Long utilisateurId, Long id) {
        return documents.findByIdAndUtilisateurId(id, utilisateurId)
                .orElseThrow(() -> new RessourceIntrouvableException("Document introuvable."));
    }

    /** Ne fait pas confiance au « Content-Type » envoyé par le client : on lit les premiers octets. */
    private static void verifier(MultipartFile fichier) {
        if (fichier == null || fichier.isEmpty()) {
            throw new FichierInvalideException("Le fichier est vide.");
        }
        if (fichier.getSize() > TAILLE_MAX) {
            throw new FichierInvalideException("Le fichier dépasse la taille maximale de 5 Mo.");
        }
        try (InputStream contenu = fichier.getInputStream()) {
            byte[] debut = contenu.readNBytes(SIGNATURE_PDF.length);
            if (!java.util.Arrays.equals(debut, SIGNATURE_PDF)) {
                throw new FichierInvalideException("Seuls les fichiers PDF sont acceptés.");
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture du fichier envoyé impossible.", e);
        }
    }

    /** Nom saisi, sinon nom du fichier sans « .pdf » ; caractères de contrôle retirés, 150 max. */
    private static String nomAffiche(String saisi, String nomFichier) {
        String brut = (saisi != null && !saisi.isBlank()) ? saisi : nomFichier;
        if (brut == null || brut.isBlank()) {
            brut = "Document";
        }
        brut = brut.replaceAll("\\p{Cntrl}", "").trim();
        if (brut.toLowerCase().endsWith(".pdf") && brut.length() > 4) {
            brut = brut.substring(0, brut.length() - 4);
        }
        if (brut.isBlank()) {
            brut = "Document";
        }
        return brut.length() > 150 ? brut.substring(0, 150) : brut;
    }
}
