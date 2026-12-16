package com.jobtrack.services;

import com.jobtrack.exceptions.EnvoiImpossibleException;
import com.jobtrack.exceptions.RegleMetierException;
import com.jobtrack.models.Candidature;
import com.jobtrack.models.Document;
import com.jobtrack.models.Entreprise;
import com.jobtrack.models.StatutEmail;
import com.jobtrack.models.Utilisateur;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

/**
 * Envoie une candidature par e-mail au contact de l'entreprise, via le serveur SMTP configuré
 * (spring.mail.*, Mailtrap en développement), avec le CV et la lettre liés en pièces jointes.
 *
 * Contenu : gabarits src/main/resources/mails/candidature.* et relance.* (versions HTML et texte envoyées ensemble).
 * Expéditeur : app.mail.from ; « Répondre à » : l'étudiant, pour que l'entreprise lui réponde directement.
 * Un échec d'envoi n'empêche jamais l'enregistrement : il est noté sur la candidature (statutEmail).
 */
@Service
public class EnvoiCandidatureService {

    private static final Logger LOG = LoggerFactory.getLogger(EnvoiCandidatureService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);

    private final JavaMailSender smtp;
    private final StockageFichierService fichiers;
    private final TemplateEngine gabarits;
    private final String expediteur;

    public EnvoiCandidatureService(JavaMailSender smtp, StockageFichierService fichiers, TemplateEngine gabaritsMail,
            @Value("${app.mail.from}") String expediteur) {
        this.smtp = smtp;
        this.fichiers = fichiers;
        this.gabarits = gabaritsMail;
        this.expediteur = expediteur;
    }

    /** Envoie la candidature et note le résultat sur l'entité (à enregistrer par l'appelant). */
    public void envoyer(Candidature c) {
        Entreprise entreprise = c.getEntreprise();
        String destinataire = entreprise.getContactEmail();
        c.setEmailDate(LocalDateTime.now());
        c.setEmailDestinataire(destinataire);
        if (destinataire == null || destinataire.isBlank()) {
            c.setStatutEmail(StatutEmail.SANS_CONTACT);
            return;
        }
        try {
            smtp.send(message(c, destinataire, "Candidature : ", "candidature"));
            c.setStatutEmail(StatutEmail.ENVOYE);
        } catch (MessagingException | RuntimeException e) { // MailException, fichier illisible…
            LOG.warn("Envoi de la candidature {} à {} impossible : {}", c.getId(), destinataire, e.getMessage());
            c.setStatutEmail(StatutEmail.ECHEC);
        }
    }

    /**
     * Relance : rappel au contact de l'entreprise, CV et lettre joints à nouveau.
     * Demandée explicitement, donc un problème est signalé à l'appelant (et non noté en silence).
     */
    public void relancer(Candidature c) {
        String destinataire = c.getEntreprise().getContactEmail();
        if (destinataire == null || destinataire.isBlank()) {
            throw new RegleMetierException("L'entreprise n'a pas d'adresse e-mail de contact : ajoutez-la dans Entreprises.");
        }
        try {
            smtp.send(message(c, destinataire, "Relance : candidature ", "relance"));
        } catch (MessagingException | RuntimeException e) {
            LOG.warn("Relance de la candidature {} à {} impossible : {}", c.getId(), destinataire, e.getMessage());
            throw new EnvoiImpossibleException("La relance n'a pas pu être envoyée (serveur de messagerie indisponible). Réessayez plus tard.");
        }
    }

    private MimeMessage message(Candidature c, String destinataire, String prefixeObjet, String gabarit) throws MessagingException {
        Utilisateur etudiant = c.getUtilisateur();
        String nomEtudiant = nomComplet(etudiant);

        MimeMessage message = smtp.createMimeMessage();
        MimeMessageHelper m = new MimeMessageHelper(message, true, "UTF-8");
        try {
            m.setFrom(expediteur, nomEtudiant + " via JobTrack");
        } catch (java.io.UnsupportedEncodingException e) {
            m.setFrom(expediteur);
        }
        m.setTo(destinataire);
        if (etudiant.getEmail() != null) {
            m.setReplyTo(etudiant.getEmail());
        }
        m.setSubject(prefixeObjet + c.getPoste() + " — " + nomEtudiant);
        Context variables = variables(c, etudiant, nomEtudiant);
        m.setText(gabarits.process(gabarit + ".txt", variables), gabarits.process(gabarit + ".html", variables));
        joindre(m, c.getCv(), "CV");
        joindre(m, c.getLettre(), "Lettre de motivation");
        return message;
    }

    /** Variables des gabarits mails/candidature.* et mails/relance.* */
    private static Context variables(Candidature c, Utilisateur etudiant, String nomEtudiant) {
        Entreprise e = c.getEntreprise();
        List<String> pieces = new ArrayList<>();
        if (c.getCv() != null) {
            pieces.add(nomFichier(c.getCv(), "CV"));
        }
        if (c.getLettre() != null) {
            pieces.add(nomFichier(c.getLettre(), "Lettre de motivation"));
        }
        Context v = new Context(Locale.FRENCH);
        v.setVariable("bonjour", e.getContactNom() == null || e.getContactNom().isBlank() ? "Bonjour," : "Bonjour " + e.getContactNom() + ",");
        v.setVariable("typeLibelle", switch (c.getType()) {
            case STAGE -> "Stage";
            case EMPLOI -> "Emploi";
        });
        v.setVariable("typePoste", switch (c.getType()) {
            case STAGE -> "un stage";
            case EMPLOI -> "un emploi";
        });
        v.setVariable("poste", c.getPoste());
        v.setVariable("entreprise", e.getNom());
        v.setVariable("nomEtudiant", nomEtudiant);
        v.setVariable("emailEtudiant", etudiant.getEmail());
        v.setVariable("pieces", pieces);
        v.setVariable("dateEnvoi", c.getDateEnvoi().format(DATE));
        return v;
    }

    private void joindre(MimeMessageHelper m, Document d, String libelle) throws MessagingException {
        if (d == null) {
            return;
        }
        m.addAttachment(nomFichier(d, libelle), fichiers.lire(d.getCheminFichier()), "application/pdf");
    }

    /** Nom du PDF joint : nom du document (sans caractères interdits dans un nom de fichier) + .pdf */
    private static String nomFichier(Document d, String libelle) {
        String nom = d.getNom() == null || d.getNom().isBlank() ? libelle : d.getNom();
        return nom.replaceAll("[\\\\/:*?\"<>|]", "_") + ".pdf";
    }

    private static String nomComplet(Utilisateur u) {
        String nom = ((u.getPrenom() == null ? "" : u.getPrenom()) + " " + (u.getNom() == null ? "" : u.getNom())).trim();
        return nom.isEmpty() ? u.getEmail() : nom;
    }
}
