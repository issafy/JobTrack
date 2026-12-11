import { DatePipe, PercentPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Statut } from '../../core/models';
import { LIBELLES_MODE, LIBELLES_STATUT, STATUTS } from '../../core/regles';
import { AuthService } from '../../core/services/auth.service';
import { CandidatureService } from '../../core/services/candidature.service';
import { EntrepriseService } from '../../core/services/entreprise.service';
import { EntretienService } from '../../core/services/entretien.service';
import { StatistiquesService } from '../../core/services/statistiques.service';
import { Icon } from '../../shared/icon';

const COULEUR_STATUT: Record<Statut, string> = {
  ENVOYE: 'var(--jt-chart-envoye)',
  ENTRETIEN: 'var(--jt-chart-entretien)',
  ACCEPTE: 'var(--jt-chart-accepte)',
  REFUSE: 'var(--jt-chart-refuse)',
};

/**
 * Écran 2 : tableau de bord.
 * Graphiques en CSS pour rester fidèles à la maquette ; le cahier des charges
 * prévoit Chart.js : remplacer les deux blocs graphiques par des <canvas> si besoin.
 */
@Component({
  selector: 'app-tableau-de-bord',
  imports: [RouterLink, DatePipe, PercentPipe, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './tableau-de-bord.html',
  styleUrl: './tableau-de-bord.scss',
})
export class TableauDeBord {
  private readonly candidatureService = inject(CandidatureService);
  private readonly entrepriseService = inject(EntrepriseService);
  private readonly entretienService = inject(EntretienService);
  private readonly statsService = inject(StatistiquesService);

  readonly utilisateur = inject(AuthService).utilisateur;
  readonly aujourdhui = new Date();
  readonly stats = this.statsService.statistiques;

  readonly envoisCeMois = computed(() => this.stats().envoisParMois.at(-1)?.nombre ?? 0);
  readonly nbAvecEntretien = computed(() => Math.round(this.stats().tauxEntretien * this.stats().total));

  readonly repartition = computed(() =>
    STATUTS.map((s) => ({
      statut: s,
      libelle: LIBELLES_STATUT[s],
      nombre: this.stats().parStatut[s],
      couleur: COULEUR_STATUT[s],
    })),
  );

  readonly resumeRepartition = computed(() =>
    this.repartition().map((r) => `${r.libelle} ${r.nombre}`).join(', '),
  );

  readonly barres = computed(() => {
    const mois = this.stats().envoisParMois;
    const max = Math.max(1, ...mois.map((m) => m.nombre));
    return mois.map((m, i) => ({
      ...m,
      hauteur: Math.round((m.nombre / max) * 156),
      enCours: i === mois.length - 1,
    }));
  });

  readonly resumeBarres = computed(() => this.barres().map((b) => `${b.mois} ${b.nombre}`).join(', '));

  readonly prochainsEntretiens = computed(() => {
    const maintenant = new Date().toISOString().slice(0, 16);
    return this.entretienService
      .entretiens()
      .filter((e) => e.dateHeure >= maintenant)
      .sort((a, b) => a.dateHeure.localeCompare(b.dateHeure))
      .slice(0, 3)
      .map((e) => {
        const c = this.candidatureService.parId(e.candidatureId);
        return {
          ...e,
          date: new Date(e.dateHeure),
          poste: c?.poste ?? '',
          entreprise: c ? this.entrepriseService.parId(c.entrepriseId)?.nom ?? '' : '',
          modeLibelle: LIBELLES_MODE[e.mode],
        };
      });
  });

  readonly relances = computed(() =>
    this.statsService.relances().map((r) => ({
      ...r,
      entreprise: this.entrepriseService.parId(r.candidature.entrepriseId)?.nom ?? '',
    })),
  );
}
