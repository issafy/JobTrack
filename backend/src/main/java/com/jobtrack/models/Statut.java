package com.jobtrack.models;

/** Statut d'une candidature (statutCandidature dans le diagramme). */
public enum Statut {
    ENVOYE,
    ENTRETIEN,
    ACCEPTE,
    REFUSE;

    /** ENVOYE → ENTRETIEN, ACCEPTE, REFUSE ; ENTRETIEN → ACCEPTE, REFUSE ; ACCEPTE et REFUSE sont finaux. */
    public boolean peutPasserA(Statut cible) {
        return switch (this) {
            case ENVOYE -> cible == ENTRETIEN || cible == ACCEPTE || cible == REFUSE;
            case ENTRETIEN -> cible == ACCEPTE || cible == REFUSE;
            case ACCEPTE, REFUSE -> false;
        };
    }
}
