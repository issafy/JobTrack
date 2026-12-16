package com.jobtrack.models;

/** Résultat de l'envoi de la candidature par e-mail à l'entreprise (null : envoi non demandé). */
public enum StatutEmail {
    /** Remis au serveur SMTP. */
    ENVOYE,
    /** Le serveur SMTP a refusé ou n'a pas répondu ; la candidature est quand même enregistrée. */
    ECHEC,
    /** L'entreprise n'a pas d'e-mail de contact : rien n'a été envoyé. */
    SANS_CONTACT
}
