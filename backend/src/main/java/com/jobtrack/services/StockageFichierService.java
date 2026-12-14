package com.jobtrack.services;

import com.jobtrack.exceptions.RessourceIntrouvableException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

/**
 * Lit et écrit les fichiers sur le disque (dossier « app.storage.dir »).
 * Le nom du fichier est généré par le serveur (UUID) : le nom envoyé par le client n'est jamais
 * utilisé comme chemin, ce qui empêche toute attaque par « ../ » (path traversal).
 */
@Service
public class StockageFichierService {

    private static final Logger LOG = LoggerFactory.getLogger(StockageFichierService.class);

    private final Path racine;

    public StockageFichierService(@Value("${app.storage.dir}") String dossier) {
        this.racine = Path.of(dossier).toAbsolutePath().normalize();
    }

    /** Enregistre le contenu et renvoie le chemin RELATIF à stocker en base (ex. « 3/ab12....pdf »). */
    public String enregistrer(Long utilisateurId, InputStream contenu) {
        String relatif = utilisateurId + "/" + UUID.randomUUID() + ".pdf";
        Path cible = resoudre(relatif);
        try {
            Files.createDirectories(cible.getParent());
            Files.copy(contenu, cible, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Écriture du fichier impossible.", e);
        }
        return relatif;
    }

    public Resource lire(String relatif) {
        Path chemin = resoudre(relatif);
        if (!Files.isReadable(chemin)) {
            throw new RessourceIntrouvableException("Fichier introuvable.");
        }
        return new PathResource(chemin);
    }

    /** Suppression « au mieux » : un échec est journalisé mais ne bloque pas l'utilisateur. */
    public void supprimer(String relatif) {
        try {
            Files.deleteIfExists(resoudre(relatif));
        } catch (IOException | RuntimeException e) {
            LOG.warn("Suppression du fichier {} impossible : {}", relatif, e.getMessage());
        }
    }

    /** Garde-fou : le chemin final doit rester DANS le dossier de stockage. */
    private Path resoudre(String relatif) {
        Path chemin = racine.resolve(relatif).normalize();
        if (!chemin.startsWith(racine)) {
            throw new IllegalArgumentException("Chemin hors du dossier de stockage.");
        }
        return chemin;
    }
}
