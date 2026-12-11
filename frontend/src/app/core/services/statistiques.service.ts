import { computed, inject, Injectable } from '@angular/core';
import { Statistiques, Statut } from '../models';
import { joursEntre, JOURS_AVANT_RELANCE } from '../regles';
import { CandidatureService } from './candidature.service';
import { EntretienService } from './entretien.service';

const MOIS_COURTS = ['Janv.', 'Févr.', 'Mars', 'Avr.', 'Mai', 'Juin', 'Juil.', 'Août', 'Sept.', 'Oct.', 'Nov.', 'Déc.'];

/**
 * Démo : calculé côté front à partir des signaux.
 * API : GET /api/statistiques renverra directement un objet Statistiques.
 */
@Injectable({ providedIn: 'root' })
export class StatistiquesService {
  private readonly candidatureService = inject(CandidatureService);
  private readonly entretienService = inject(EntretienService);

  readonly statistiques = computed<Statistiques>(() => {
    const cands = this.candidatureService.candidatures();
    const total = cands.length;

    const parStatut: Record<Statut, number> = { ENVOYE: 0, ENTRETIEN: 0, ACCEPTE: 0, REFUSE: 0 };
    cands.forEach((c) => parStatut[c.statut]++);

    // Taux d'entretien = candidatures ayant au moins un entretien ÷ total
    const avecEntretien = new Set(this.entretienService.entretiens().map((e) => e.candidatureId));
    const nbAvecEntretien = cands.filter((c) => avecEntretien.has(c.id)).length;

    // Envois des 4 derniers mois, mois en cours inclus
    const now = new Date();
    const envoisParMois = [];
    for (let i = 3; i >= 0; i--) {
      const d = new Date(now.getFullYear(), now.getMonth() - i, 1);
      const cle = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
      envoisParMois.push({
        mois: MOIS_COURTS[d.getMonth()],
        nombre: cands.filter((c) => c.dateEnvoi.startsWith(cle)).length,
      });
    }

    return {
      total,
      parStatut,
      tauxEntretien: total ? nbAvecEntretien / total : 0,
      tauxAcceptation: total ? parStatut.ACCEPTE / total : 0,
      envoisParMois,
    };
  });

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
