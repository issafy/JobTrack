/**
 * Modèle de données côté Angular.
 * Reprend les six entités du cahier des charges (section 3).
 * Les noms de champs doivent correspondre aux DTO renvoyés par Spring :
 * à vérifier avec l'équipe back avant de brancher l'API.
 */

export type Statut = 'ENVOYE' | 'ENTRETIEN' | 'ACCEPTE' | 'REFUSE';
export type TypeCandidature = 'STAGE' | 'EMPLOI';
export type TypeDocument = 'CV' | 'LETTRE';
export type ModeEntretien = 'VISIO' | 'PRESENTIEL' | 'TELEPHONE';
/** Résultat de l'envoi de la candidature par e-mail à l'entreprise. */
export type StatutEmail = 'ENVOYE' | 'ECHEC' | 'SANS_CONTACT';

/** Rôle renvoyé par GET /api/utilisateurs/moi (affichage seulement : Spring vérifie chaque endpoint). */
export type Role = 'ETUDIANT' | 'SUPER_ADMIN';

export interface Utilisateur {
  id: number;
  nom: string;
  prenom: string;
  email: string;
  role: Role;
  /** Préférence : envoyer chaque nouvelle candidature par e-mail à l'entreprise. */
  envoiAutomatique: boolean;
}

export interface Entreprise {
  id: number;
  nom: string;
  secteur: string;
  ville: string;
  siteWeb: string;
  contactNom: string;
  contactEmail: string;
  contactTel: string;
}

export interface Candidature {
  id: number;
  poste: string;
  type: TypeCandidature;
  /** Date au format ISO « AAAA-MM-JJ ». */
  dateEnvoi: string;
  statut: Statut;
  source: string;
  notes: string;
  entrepriseId: number;
  cvId: number | null;
  lettreId: number | null;
  /** Envoi par e-mail à l'entreprise (absent/null : non demandé). Renseigné par le serveur. */
  statutEmail?: StatutEmail | null;
  emailDestinataire?: string | null;
  /** Date et heure ISO de l'envoi (ou de la tentative). */
  emailDate?: string | null;
  /** Dernière relance envoyée par e-mail (date et heure ISO) ; le délai avant relance repart de là. */
  derniereRelance?: string | null;
  nbRelances?: number;
}

export interface DocumentPdf {
  id: number;
  nom: string;
  type: TypeDocument;
  cheminFichier: string;
  /** Date au format ISO « AAAA-MM-JJ ». */
  dateAjout: string;
  /** Taille en octets (affichage uniquement). */
  taille: number;
}

export interface Entretien {
  id: number;
  candidatureId: number;
  /** Date et heure au format ISO « AAAA-MM-JJTHH:mm ». */
  dateHeure: string;
  mode: ModeEntretien;
  lieuOuLien: string;
  notes: string;
}

export interface HistoriqueStatut {
  id: number;
  candidatureId: number;
  /** null pour la création de la candidature. */
  ancienStatut: Statut | null;
  nouveauStatut: Statut;
  /** Date au format ISO « AAAA-MM-JJ ». */
  date: string;
}

/** Réponse attendue de GET /api/statistiques. */
export interface Statistiques {
  total: number;
  parStatut: Record<Statut, number>;
  tauxEntretien: number;
  tauxAcceptation: number;
  envoisParMois: { mois: string; nombre: number }[];
}

/* ---- Super admin (GET /api/admin/**) ---- */

/** Ligne de GET /api/admin/etudiants. */
export interface EtudiantResume {
  id: number;
  email: string;
  nom: string | null;
  prenom: string | null;
  nbCandidatures: number;
}

/** Statistiques telles que l'API les renvoie : taux en POURCENTAGE, mois « AAAA-MM ». */
export interface StatistiquesApi {
  total: number;
  parStatut: Record<Statut, number>;
  tauxEntretien: number;
  tauxAcceptation: number;
  envoisParMois: { mois: string; nombre: number }[];
}

/** GET /api/admin/etudiants/{id} */
export interface EtudiantDetail {
  id: number;
  email: string;
  nom: string | null;
  prenom: string | null;
  nbEntreprises: number;
  nbDocuments: number;
  statistiques: StatistiquesApi;
}

/** GET /api/admin/statistiques (taux en pourcentage). */
export interface StatistiquesGlobales {
  nbEtudiants: number;
  nbEntreprises: number;
  nbCandidatures: number;
  nbEntretiens: number;
  nbDocuments: number;
  parStatut: Record<Statut, number>;
  tauxEntretien: number;
  tauxAcceptation: number;
}
