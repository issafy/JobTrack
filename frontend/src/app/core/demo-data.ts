import { Candidature, DocumentPdf, Entreprise, Entretien, HistoriqueStatut, Utilisateur } from './models';

/**
 * Jeu de démonstration (fictif).
 * Sert tant que l'API n'est pas branchée ; à supprimer ensuite.
 */

export const DEMO_UTILISATEUR: Utilisateur = {
  id: 1,
  prenom: 'Yanis',
  nom: 'Amrani',
  email: 'yanis.amrani@ecole.fr',
  role: 'ETUDIANT',
  envoiAutomatique: false,
};

export const DEMO_ENTREPRISES: Entreprise[] = [
  { id: 1, nom: 'Atlas Numérique', secteur: 'ESN', ville: 'Paris', siteWeb: 'https://atlas-numerique.fr', contactNom: 'Claire Morel', contactEmail: 'c.morel@atlas-numerique.fr', contactTel: '' },
  { id: 2, nom: 'Kerval Banque', secteur: 'Banque', ville: 'Nantes', siteWeb: '', contactNom: 'Service recrutement', contactEmail: 'recrutement@kerval.fr', contactTel: '' },
  { id: 3, nom: 'Nordel Systèmes', secteur: 'Industrie logicielle', ville: 'Lyon', siteWeb: '', contactNom: 'Hugo Lambert', contactEmail: '', contactTel: '04 72 00 00 00' },
  { id: 4, nom: 'Brisa Cloud', secteur: 'Hébergement', ville: 'Lille', siteWeb: '', contactNom: 'Inès Garnier', contactEmail: 'ines.garnier@brisa.cloud', contactTel: '' },
  { id: 5, nom: 'Lumen Conseil', secteur: 'Conseil en sécurité', ville: 'Paris', siteWeb: '', contactNom: 'Marc Petit', contactEmail: 'm.petit@lumen-conseil.fr', contactTel: '' },
  { id: 6, nom: 'Ondine Santé', secteur: 'Santé', ville: 'Rennes', siteWeb: '', contactNom: 'Léa Roux', contactEmail: 'lea.roux@ondine-sante.fr', contactTel: '' },
  { id: 7, nom: 'Vectis Logiciels', secteur: 'Éditeur', ville: 'Toulouse', siteWeb: '', contactNom: 'Paul Henry', contactEmail: 'p.henry@vectis.fr', contactTel: '' },
];

export const DEMO_DOCUMENTS: DocumentPdf[] = [
  { id: 1, nom: 'CV — v3 développeur web', type: 'CV', cheminFichier: 'cv-v3.pdf', dateAjout: '2026-11-28', taille: 186_000 },
  { id: 2, nom: 'CV — v2 sécurité', type: 'CV', cheminFichier: 'cv-v2.pdf', dateAjout: '2026-11-02', taille: 180_000 },
  { id: 3, nom: 'CV — v1', type: 'CV', cheminFichier: 'cv-v1.pdf', dateAjout: '2026-09-20', taille: 165_000 },
  { id: 4, nom: 'Lettre — Atlas Numérique', type: 'LETTRE', cheminFichier: 'lettre-atlas.pdf', dateAjout: '2026-12-01', taille: 65_000 },
  { id: 5, nom: 'Lettre — Brisa Cloud', type: 'LETTRE', cheminFichier: 'lettre-brisa.pdf', dateAjout: '2026-11-26', taille: 59_000 },
  { id: 6, nom: 'Lettre — modèle stage', type: 'LETTRE', cheminFichier: 'lettre-modele.pdf', dateAjout: '2026-10-10', taille: 62_000 },
];

export const DEMO_CANDIDATURES: Candidature[] = [
  { id: 1, poste: 'Stage développeur Angular', type: 'STAGE', dateEnvoi: '2026-12-02', statut: 'ENTRETIEN', source: 'Site carrière', notes: 'Équipe produit de 8 personnes. Stack Angular + API Java.', entrepriseId: 1, cvId: 1, lettreId: 4 },
  { id: 2, poste: 'Développeur Java junior', type: 'EMPLOI', dateEnvoi: '2026-11-24', statut: 'ENVOYE', source: 'Indeed', notes: '', entrepriseId: 2, cvId: 1, lettreId: null },
  { id: 3, poste: 'Ingénieur DevOps junior', type: 'EMPLOI', dateEnvoi: '2026-11-20', statut: 'ENTRETIEN', source: 'Salon de l\'école', notes: '', entrepriseId: 3, cvId: 1, lettreId: 6 },
  { id: 4, poste: 'Stage ingénieur sécurité', type: 'STAGE', dateEnvoi: '2026-11-27', statut: 'ENVOYE', source: 'Site carrière', notes: '', entrepriseId: 4, cvId: 2, lettreId: 5 },
  { id: 5, poste: 'Analyste cybersécurité', type: 'EMPLOI', dateEnvoi: '2026-11-30', statut: 'ENVOYE', source: 'LinkedIn', notes: '', entrepriseId: 5, cvId: 1, lettreId: null },
  { id: 6, poste: 'Stage analyste SOC', type: 'STAGE', dateEnvoi: '2026-12-05', statut: 'ENTRETIEN', source: 'Candidature spontanée', notes: '', entrepriseId: 6, cvId: 1, lettreId: 6 },
  { id: 7, poste: 'Stage backend Spring Boot', type: 'STAGE', dateEnvoi: '2026-10-15', statut: 'ACCEPTE', source: 'Site carrière', notes: '', entrepriseId: 7, cvId: 2, lettreId: 6 },
  { id: 8, poste: 'Stage data engineer', type: 'STAGE', dateEnvoi: '2026-10-08', statut: 'REFUSE', source: 'Welcome to the Jungle', notes: '', entrepriseId: 1, cvId: 3, lettreId: null },
  { id: 9, poste: 'Stage pentest', type: 'STAGE', dateEnvoi: '2026-09-22', statut: 'REFUSE', source: 'Site carrière', notes: '', entrepriseId: 5, cvId: 3, lettreId: 6 },
  { id: 10, poste: 'Développeur full-stack', type: 'EMPLOI', dateEnvoi: '2026-12-08', statut: 'ENVOYE', source: 'Site carrière', notes: '', entrepriseId: 7, cvId: 1, lettreId: null },
  { id: 11, poste: 'Stage administration Linux', type: 'STAGE', dateEnvoi: '2026-10-29', statut: 'ACCEPTE', source: 'Réseau', notes: '', entrepriseId: 2, cvId: 2, lettreId: null },
  { id: 12, poste: 'Stage support applicatif', type: 'STAGE', dateEnvoi: '2026-11-05', statut: 'REFUSE', source: 'Indeed', notes: '', entrepriseId: 4, cvId: 2, lettreId: null },
];

export const DEMO_ENTRETIENS: Entretien[] = [
  { id: 1, candidatureId: 1, dateHeure: '2026-12-05T11:00', mode: 'TELEPHONE', lieuOuLien: 'Échange RH', notes: 'Premier échange, retour positif.' },
  { id: 2, candidatureId: 1, dateHeure: '2026-12-14T10:00', mode: 'VISIO', lieuOuLien: 'meet.atlas-numerique.fr/stage', notes: 'Entretien technique avec le lead front.' },
  { id: 3, candidatureId: 3, dateHeure: '2026-12-16T14:30', mode: 'PRESENTIEL', lieuOuLien: 'Lyon, 3e', notes: '' },
  { id: 4, candidatureId: 6, dateHeure: '2026-12-21T09:30', mode: 'TELEPHONE', lieuOuLien: 'Appel du recruteur', notes: '' },
  { id: 5, candidatureId: 7, dateHeure: '2026-10-28T10:00', mode: 'PRESENTIEL', lieuOuLien: 'Toulouse', notes: '' },
  { id: 6, candidatureId: 11, dateHeure: '2026-11-10T15:00', mode: 'VISIO', lieuOuLien: 'Teams', notes: '' },
];

export const DEMO_HISTORIQUE: HistoriqueStatut[] = [
  { id: 1, candidatureId: 1, ancienStatut: null, nouveauStatut: 'ENVOYE', date: '2026-12-02' },
  { id: 2, candidatureId: 1, ancienStatut: 'ENVOYE', nouveauStatut: 'ENTRETIEN', date: '2026-12-05' },
  { id: 3, candidatureId: 2, ancienStatut: null, nouveauStatut: 'ENVOYE', date: '2026-11-24' },
  { id: 4, candidatureId: 3, ancienStatut: null, nouveauStatut: 'ENVOYE', date: '2026-11-20' },
  { id: 5, candidatureId: 3, ancienStatut: 'ENVOYE', nouveauStatut: 'ENTRETIEN', date: '2026-12-01' },
  { id: 6, candidatureId: 4, ancienStatut: null, nouveauStatut: 'ENVOYE', date: '2026-11-27' },
  { id: 7, candidatureId: 5, ancienStatut: null, nouveauStatut: 'ENVOYE', date: '2026-11-30' },
  { id: 8, candidatureId: 6, ancienStatut: null, nouveauStatut: 'ENVOYE', date: '2026-12-05' },
  { id: 9, candidatureId: 6, ancienStatut: 'ENVOYE', nouveauStatut: 'ENTRETIEN', date: '2026-12-09' },
  { id: 10, candidatureId: 7, ancienStatut: null, nouveauStatut: 'ENVOYE', date: '2026-10-15' },
  { id: 11, candidatureId: 7, ancienStatut: 'ENVOYE', nouveauStatut: 'ENTRETIEN', date: '2026-10-22' },
  { id: 12, candidatureId: 7, ancienStatut: 'ENTRETIEN', nouveauStatut: 'ACCEPTE', date: '2026-11-03' },
  { id: 13, candidatureId: 8, ancienStatut: null, nouveauStatut: 'ENVOYE', date: '2026-10-08' },
  { id: 14, candidatureId: 8, ancienStatut: 'ENVOYE', nouveauStatut: 'REFUSE', date: '2026-10-20' },
  { id: 15, candidatureId: 9, ancienStatut: null, nouveauStatut: 'ENVOYE', date: '2026-09-22' },
  { id: 16, candidatureId: 9, ancienStatut: 'ENVOYE', nouveauStatut: 'REFUSE', date: '2026-10-02' },
  { id: 17, candidatureId: 10, ancienStatut: null, nouveauStatut: 'ENVOYE', date: '2026-12-08' },
  { id: 18, candidatureId: 11, ancienStatut: null, nouveauStatut: 'ENVOYE', date: '2026-10-29' },
  { id: 19, candidatureId: 11, ancienStatut: 'ENVOYE', nouveauStatut: 'ENTRETIEN', date: '2026-11-04' },
  { id: 20, candidatureId: 11, ancienStatut: 'ENTRETIEN', nouveauStatut: 'ACCEPTE', date: '2026-11-18' },
  { id: 21, candidatureId: 12, ancienStatut: null, nouveauStatut: 'ENVOYE', date: '2026-11-05' },
  { id: 22, candidatureId: 12, ancienStatut: 'ENVOYE', nouveauStatut: 'REFUSE', date: '2026-11-19' },
];
