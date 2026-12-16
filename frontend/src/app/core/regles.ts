import { Candidature, ModeEntretien, Statut, TypeCandidature } from './models';

/**
 * Règles de gestion du cahier des charges (section 3).
 * Le front les applique pour l'affichage ; Spring doit les appliquer aussi.
 */

export const LIBELLES_STATUT: Record<Statut, string> = {
  ENVOYE: 'Envoyé',
  ENTRETIEN: 'Entretien',
  ACCEPTE: 'Accepté',
  REFUSE: 'Refusé',
};

export const STATUTS: Statut[] = ['ENVOYE', 'ENTRETIEN', 'ACCEPTE', 'REFUSE'];

export const LIBELLES_TYPE: Record<TypeCandidature, string> = {
  STAGE: 'Stage',
  EMPLOI: 'Emploi',
};

export const LIBELLES_MODE: Record<ModeEntretien, string> = {
  VISIO: 'Visio',
  PRESENTIEL: 'Présentiel',
  TELEPHONE: 'Téléphone',
};

/** Transitions permises : envoyé → entretien, accepté ou refusé ; entretien → accepté ou refusé. */
export const TRANSITIONS: Record<Statut, Statut[]> = {
  ENVOYE: ['ENTRETIEN', 'ACCEPTE', 'REFUSE'],
  ENTRETIEN: ['ACCEPTE', 'REFUSE'],
  ACCEPTE: [],
  REFUSE: [],
};

export function transitionPermise(de: Statut, vers: Statut): boolean {
  return TRANSITIONS[de].includes(vers);
}

/** Une candidature « envoyée » sans réponse depuis ce nombre de jours est à relancer. */
export const JOURS_AVANT_RELANCE = 10;

/**
 * Jours sans nouvelle d'une candidature : depuis la date d'envoi ou, si elle a été relancée,
 * depuis la dernière relance (même règle que GET /api/candidatures/relances).
 */
export function joursSansNouvelles(c: Pick<Candidature, 'dateEnvoi' | 'derniereRelance'>, maintenant: Date): number {
  const depuis = c.derniereRelance ? c.derniereRelance.slice(0, 10) : c.dateEnvoi;
  return joursEntre(depuis, maintenant);
}

/** Candidature « envoyée » restée sans nouvelle pendant JOURS_AVANT_RELANCE jours. */
export function estARelancer(c: Pick<Candidature, 'statut' | 'dateEnvoi' | 'derniereRelance'>, maintenant: Date): boolean {
  return c.statut === 'ENVOYE' && joursSansNouvelles(c, maintenant) >= JOURS_AVANT_RELANCE;
}

/** Taille maximale d'un document : 5 Mo. */
export const TAILLE_MAX_DOCUMENT = 5 * 1024 * 1024;

/** Nombre de jours entiers entre deux dates ISO (AAAA-MM-JJ). */
export function joursEntre(debutIso: string, fin: Date): number {
  const debut = new Date(debutIso + 'T00:00:00');
  const finJour = new Date(fin.getFullYear(), fin.getMonth(), fin.getDate());
  return Math.floor((finJour.getTime() - debut.getTime()) / 86_400_000);
}

/** Date du jour au format ISO local (AAAA-MM-JJ). */
export function aujourdhuiIso(): string {
  const d = new Date();
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const jj = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${mm}-${jj}`;
}
