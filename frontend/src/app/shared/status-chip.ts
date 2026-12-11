import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { Statut } from '../core/models';
import { LIBELLES_STATUT } from '../core/regles';

/** Pastille de statut : <app-status-chip [statut]="c.statut" /> */
@Component({
  selector: 'app-status-chip',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<span class="chip" [class]="'chip-' + statut().toLowerCase()" [class.lg]="large()">{{ libelle() }}</span>`,
  styles: `
    :host { display: inline-flex; }
    .chip {
      display: inline-flex; align-items: center; height: 24px; padding: 0 10px;
      border-radius: 999px; font-size: 12px; font-weight: 600; white-space: nowrap;
    }
    .chip.lg { height: 28px; padding: 0 12px; font-size: 13px; }
    .chip-envoye { background: var(--jt-envoye-bg); color: var(--jt-envoye-fg); }
    .chip-entretien { background: var(--jt-entretien-bg); color: var(--jt-entretien-fg); }
    .chip-accepte { background: var(--jt-accepte-bg); color: var(--jt-accepte-fg); }
    .chip-refuse { background: var(--jt-refuse-bg); color: var(--jt-refuse-fg); }
  `,
})
export class StatusChip {
  readonly statut = input.required<Statut>();
  readonly large = input(false);
  readonly libelle = computed(() => LIBELLES_STATUT[this.statut()]);
}
