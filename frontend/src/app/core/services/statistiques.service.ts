import { HttpClient } from '@angular/common/http';
import { computed, effect, inject, Injectable, signal, untracked } from '@angular/core';
import { API } from '../api';
import { Statistiques, Statut } from '../models';
import { joursEntre, JOURS_AVANT_RELANCE } from '../regles';
import { CandidatureService } from './candidature.service';
import { EntretienService } from './entretien.service';

const MOIS_COURTS = ['Janv.', 'Févr.', 'Mars', 'Avr.', 'Mai', 'Juin', 'Juil.', 'Août', 'Sept.', 'Oct.', 'Nov.', 'Déc.'];

/** Réponse de GET /api/statistiques : taux en POURCENTAGE, mois au format « AAAA-MM » (mois sans envoi absents). */
interface StatistiquesApi {
  total: number;
  parStatut: Record<Statut, number>;
  tauxEntretien: number;
  tauxAcceptation: number;
  envoisParMois: { mois: string; nombre: number }[];
}

const VIDE: Statistiques = {
  total: 0,
  parStatut: { ENVOYE: 0, ENTRETIEN: 0, ACCEPTE: 0, REFUSE: 0 },
  tauxEntretien: 0,
  tauxAcceptation: 0,
  envoisParMois: [],
};

/**
 * Les chiffres viennent de GET /api/statistiques. Ils sont rechargés à chaque fois que les
 * candidatures ou les entretiens changent. Les relances restent calculées ici à partir des candidatures.
 */
@Injectable({ providedIn: 'root' })
export class StatistiquesService {
  private readonly http = inject(HttpClient);
  private readonly candidatureService = inject(CandidatureService);
  private readonly entretienService = inject(EntretienService);

  private readonly _statistiques = signal<Statistiques>(VIDE);
  readonly statistiques = this._statistiques.asReadonly();

  /** Numéro de la dernière requête : une réponse plus ancienne qui arrive en retard est ignorée. */
  private derniere = 0;

  constructor() {
    effect(() => {
      this.candidatureService.candidatures();
      this.entretienService.entretiens();
      untracked(() => this.recharger());
    });
  }

  private recharger(): void {
    const numero = ++this.derniere;
    this.http.get<StatistiquesApi>(`${API}/statistiques`).subscribe({
      next: (s) => {
        if (numero === this.derniere) this._statistiques.set(convertir(s));
      },
      error: (e) => console.error('Statistiques indisponibles', e),
    });
  }

  /** Candidatures « envoyé » sans réponse depuis au moins 10 jours, les plus anciennes d'abord. */
  readonly relances = computed(() => {
    const now = new Date();
    return this.candidatureService
      .candidatures()
      .filter((c) => c.statut === 'ENVOYE')
      .map((c) => ({ candidature: c, jours: joursEntre(c.dateEnvoi, now) }))
      .filter((r) => r.jours >= JOURS_AVANT_RELANCE)
      .sort((a, b) => b.jours - a.jours);
  });
}

/** Adapte la réponse de l'API au format attendu par le tableau de bord (taux en fraction, 4 derniers mois). */
function convertir(s: StatistiquesApi): Statistiques {
  const parCle = new Map(s.envoisParMois.map((m) => [m.mois, m.nombre]));
  const maintenant = new Date();
  const envoisParMois = [];
  for (let i = 3; i >= 0; i--) {
    const d = new Date(maintenant.getFullYear(), maintenant.getMonth() - i, 1);
    const cle = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
    envoisParMois.push({ mois: MOIS_COURTS[d.getMonth()], nombre: parCle.get(cle) ?? 0 });
  }
  return {
    total: s.total,
    parStatut: { ...VIDE.parStatut, ...s.parStatut },
    tauxEntretien: s.tauxEntretien / 100,
    tauxAcceptation: s.tauxAcceptation / 100,
    envoisParMois,
  };
}
