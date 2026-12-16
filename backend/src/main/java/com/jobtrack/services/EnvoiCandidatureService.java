package com.jobtrack.services;

import com.jobtrack.models.Candidature;
import com.jobtrack.models.Document;
import com.jobtrack.models.Entreprise;
import com.jobtrack.models.StatutEmail;
import com.jobtrack.models.Utilisateur;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * Envoie une candidature par e-mail au contact de l'entreprise, via le serveur SMTP configuré
 * (spring.mail.*, Mailtrap en développement), avec le CV et la lettre liés en pièces jointes.
 *
 * Expéditeur : app.mail.from ; « Répondre à » : l'étudiant, pour que l'entreprise lui réponde directement.
 * Un échec d'envoi n'empêche jamais l'enregistrement : il est noté sur la candidature (statutEmail).
 */
@Service
public class EnvoiCandidatureService {

    private static final Logger LOG = LoggerFactory.getLogger(EnvoiCandidatureService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);

    private final JavaMailSender smtp;
    private final StockageFichierService fichiers;
    private final String expediteur;

    public EnvoiCandidatureService(
            JavaMailSender smtp, StockageFichierService fichiers, @Value("${app.mail.from}") String expediteur) {
        this.smtp = smtp;
        this.fichiers = fichiers;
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
            smtp.send(message(c, destinataire));
            c.setStatutEmail(StatutEmail.ENVOYE);
        } catch (MessagingException | RuntimeException e) { // MailException, fichier illisible…
            LOG.warn("Envoi de la candidature {} à {} impossible : {}", c.getId(), destinataire, e.getMessage());
            c.setStatutEmail(StatutEmail.ECHEC);
        }
    }

    private MimeMessage message(Candidature c, String destinataire) throws MessagingException {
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
        m.setSubject("Candidature : " + c.getPoste() + " — " + nomEtudiant);
        m.setText(corps(c, nomEtudiant));
        joindre(m, c.getCv(), "CV");
        joindre(m, c.getLettre(), "Lettre de motivation");
        return message;
    }

    private static String corps(Candidature c, String nomEtudiant) {
        Entreprise e = c.getEntreprise();
        String bonjour = e.getContactNom() == null || e.getContactNom().isBlank() ? "Bonjour," : "Bonjour " + e.getContactNom() + ",";
        String type = switch (c.getType()) {
            case STAGE -> "un stage";
            case EMPLOI -> "un emploi";
        };
        StringBuilder t = new StringBuilder()
                .append(bonjour).append("\n\n")
                .append("Je vous adresse ma candidature pour ").append(type).append(" au poste de « ")
                .append(c.getPoste()).append(" » au sein de ").append(e.getNom()).append(".\n\n");
        if (c.getCv() != null || c.getLettre() != null) {
            t.append("Vous trouverez en pièces jointes ");
            if (c.getCv() != null && c.getLettre() != null) {
                t.append("mon CV et ma lettre de motivation");
            } else if (c.getCv() != null) {
                t.append("mon CV");
            } else {
                t.append("ma lettre de motivation");
            }
            t.append(".\n\n");
        }
        t.append("Je reste à votre disposition pour un entretien. Vous pouvez me répondre directement à cet e-mail.\n\n")
                .append("Cordialement,\n").append(nomEtudiant).append("\n\n")
                .append("—\nCandidature du ").append(c.getDateEnvoi().format(DATE)).append(", envoyée via JobTrack.");
        return t.toString();
    }

    private void joindre(MimeMessageHelper m, Document d, String libelle) throws MessagingException {
        if (d == null) {
            return;
        }
        String nom = (d.getNom() == null || d.getNom().isBlank() ? libelle : d.getNom()).replaceAll("[\\\\/:*?\"<>|]", "_");
        m.addAttachment(nom + ".pdf", fichiers.lire(d.getCheminFichier()), "application/pdf");
    }

    private static String nomComplet(Utilisateur u) {
        String nom = ((u.getPrenom() == null ? "" : u.getPrenom()) + " " + (u.getNom() == null ? "" : u.getNom())).trim();
        return nom.isEmpty() ? u.getEmail() : nom;
    }
}
