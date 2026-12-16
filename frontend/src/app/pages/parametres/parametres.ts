import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { AuthService } from '../../core/services/auth.service';
import { Icon } from '../../shared/icon';

/** Préférences de l'étudiant (PATCH /api/utilisateurs/moi/preferences). */
@Component({
  selector: 'app-parametres',
  imports: [Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="page">
      <div class="page-header">
        <div>
          <h1>Paramètres</h1>
          <p>Vos préférences d'envoi. Nom, e-mail et mot de passe se gèrent dans votre compte JobTrack (Keycloak).</p>
        </div>
      </div>

      @if (erreur(); as e) {
        <div class="alert alert-error" role="alert"><app-icon name="alert" /> {{ e }}</div>
      }

      <section class="card reglage">
        <div class="texte">
          <h2 class="card-title"><app-icon name="mail" [size]="18" /> Envoi automatique des candidatures</h2>
          <p class="muted">
            À l'enregistrement d'une nouvelle candidature, l'envoyer par e-mail au contact de l'entreprise,
            avec le CV et la lettre liés en pièces jointes. L'entreprise répond directement à
            {{ utilisateur()?.email }}. Vous pourrez toujours cocher ou décocher l'envoi au cas par cas.
          </p>
        </div>
        <label class="interrupteur">
          <input type="checkbox" role="switch" [checked]="utilisateur()?.envoiAutomatique" [disabled]="enCours()"
            (change)="changer($any($event.target).checked)" />
          <span class="piste" aria-hidden="true"></span>
          <span class="sr-only">Envoi automatique des candidatures</span>
        </label>
      </section>

      @if (enregistre()) {
        <p class="muted small" role="status">
          <app-icon name="check" [size]="14" />
          {{ utilisateur()?.envoiAutomatique ? 'Activé : vos nouvelles candidatures seront envoyées par e-mail.' : 'Désactivé : aucune candidature ne partira sans que vous cochiez la case.' }}
        </p>
      }
    </div>
  `,
  styles: `
    .reglage { display: flex; align-items: flex-start; justify-content: space-between; gap: 24px; }
    .texte { display: flex; flex-direction: column; gap: 8px; max-width: 640px; }
    .texte h2 { display: flex; align-items: center; gap: 8px; margin: 0; }
    .texte p { margin: 0; font-size: 14px; line-height: 1.6; }
    .small { display: flex; align-items: center; gap: 6px; font-size: 13px; margin: 0; }
    .interrupteur { position: relative; flex: none; width: 48px; height: 28px; cursor: pointer; }
    .interrupteur input { position: absolute; inset: 0; opacity: 0; margin: 0; cursor: pointer; }
    .piste { position: absolute; inset: 0; border-radius: 999px; background: var(--jt-input-border); transition: background 0.15s; }
    .piste::after {
      content: ''; position: absolute; top: 3px; left: 3px; width: 22px; height: 22px; border-radius: 50%;
      background: #fff; box-shadow: 0 1px 2px rgba(0, 0, 0, 0.2); transition: transform 0.15s;
    }
    .interrupteur input:checked + .piste { background: var(--jt-accent); }
    .interrupteur input:checked + .piste::after { transform: translateX(20px); }
    .interrupteur input:focus-visible + .piste { outline: 2px solid var(--jt-accent); outline-offset: 2px; }
    .interrupteur input:disabled + .piste { opacity: 0.6; }
  `,
})
export class Parametres {
  private readonly auth = inject(AuthService);
  readonly utilisateur = this.auth.utilisateur;
  readonly enCours = signal(false);
  readonly enregistre = signal(false);
  readonly erreur = signal<string | null>(null);

  changer(actif: boolean): void {
    this.enCours.set(true);
    this.erreur.set(null);
    this.auth.changerEnvoiAutomatique(actif).subscribe({
      next: () => {
        this.enCours.set(false);
        this.enregistre.set(true);
      },
      error: (e: Error) => {
        this.enCours.set(false);
        this.erreur.set(e.message);
      },
    });
  }
}
