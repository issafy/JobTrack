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

/** Rôles prévus pour l'affichage conditionnel (le contrôle réel reste côté Spring). */
export type Role = 'ETUDIANT' | 'RECRUTEUR' | 'ADMIN';

export interface Utilisateur {
  id: number;
  nom: string;
  prenom: string;
  email: string;
  role: Role;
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
