import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { Statut } from '../../core/models';
import { LIBELLES_STATUT, STATUTS } from '../../core/regles';

const COULEUR: Record<Statut, string> = {
  ENVOYE: 'var(--jt-chart-envoye)',
  ENTRETIEN: 'var(--jt-chart-entretien)',
  ACCEPTE: 'var(--jt-chart-accepte)',
  REFUSE: 'var(--jt-chart-refuse)',
};

/** Barre empilée + légende des candidatures par statut (même rendu que le tableau de bord étudiant). */
@Component({
  selector: 'app-repartition',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (total() > 0) {
      <div class="stacked" role="img" [attr.aria-label]="resume()">
        @for (r of lignes(); track r.statut) {
          @if (r.nombre > 0) {
            <span [style.flex]="r.nombre" [style.background]="r.couleur"></span>
          }
        }
      </div>
    } @else {
      <p class="muted">Aucune candidature pour le moment.</p>
    }
    <ul class="legend">
      @for (r of lignes(); track r.statut) {
        <li><span class="swatch" [style.background]="r.couleur"></span>{{ r.libelle }}<strong>{{ r.nombre }}</strong></li>
      }
    </ul>
  `,
  styles: `
    :host { display: flex; flex-direction: column; gap: 20px; }
    .stacked { display: flex; height: 28px; gap: 2px; border-radius: 6px; overflow: hidden; }
    .legend { list-style: none; margin: 0; padding: 0; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px 24px; }
    .legend li { display: flex; align-items: center; gap: 10px; font-size: 14px; }
    .legend strong { margin-left: auto; font-weight: 600; }
    .swatch { width: 12px; height: 12px; border-radius: 3px; }
    .muted { margin: 0; }
  `,
})
export class Repartition {
  readonly parStatut = input.required<Record<Statut, number>>();

  readonly lignes = computed(() =>
    STATUTS.map((s) => ({ statut: s, libelle: LIBELLES_STATUT[s], nombre: this.parStatut()[s] ?? 0, couleur: COULEUR[s] })),
  );
  readonly total = computed(() => this.lignes().reduce((n, r) => n + r.nombre, 0));
  readonly resume = computed(() => this.lignes().map((r) => `${r.libelle} ${r.nombre}`).join(', '));
}
