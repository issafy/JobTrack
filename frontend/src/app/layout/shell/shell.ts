import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { CandidatureService } from '../../core/services/candidature.service';
import { DocumentService } from '../../core/services/document.service';
import { EntrepriseService } from '../../core/services/entreprise.service';
import { EntretienService } from '../../core/services/entretien.service';
import { Icon } from '../../shared/icon';
import { Sidebar } from '../sidebar/sidebar';

/** Mise en page des écrans connectés : menu latéral + contenu. Sur téléphone, le menu passe au-dessus. */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, Sidebar, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <app-sidebar class="side" />
    <main class="content">
      @if (erreur(); as e) {
        <div class="alert alert-error" role="alert"><app-icon name="alert" /> {{ e }}</div>
      }
      <router-outlet />
    </main>
  `,
  styles: `
    :host {
      min-height: 100vh;
      display: flex;
      flex-wrap: wrap;
    }
    .side {
      flex: 1 1 240px;
      max-width: 100%;
    }
    .content {
      flex: 999 1 560px;
      min-width: 0;
      padding: 40px 48px 56px;
    }
    @media (min-width: 900px) {
      .side {
        position: sticky;
        top: 0;
        height: 100vh;
        max-width: 264px;
      }
    }
    @media (max-width: 640px) {
      .content { padding: 24px 16px 40px; }
    }
  `,
})
export class Shell {
  readonly erreur = signal<string | null>(null);

  /** Charge toutes les données de l'étudiant une fois, à l'entrée dans la partie connectée. */
  constructor() {
    // Le super admin n'a pas de données personnelles (et ces endpoints lui répondent 403).
    if (inject(AuthService).estAdmin()) return;
    const taches = [
      inject(EntrepriseService).charger(),
      inject(CandidatureService).charger(),
      inject(EntretienService).charger(),
      inject(DocumentService).charger(),
    ];
    for (const tache of taches) {
      tache.subscribe({ error: (e: Error) => this.erreur.set(e.message) });
    }
  }
}
