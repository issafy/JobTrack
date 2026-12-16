import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { API } from '../../core/api';
import { AuthService } from '../../core/services/auth.service';
import { Theme, ThemeService } from '../../core/services/theme.service';
import { Icon } from '../../shared/icon';

/**
 * Préférences de l'étudiant (PATCH /api/utilisateurs/moi/preferences) et mot de passe.
 * Le mot de passe se saisit sur Keycloak (GET /api/auth/mot-de-passe → action UPDATE_PASSWORD) :
 * il ne passe jamais par Angular ni par l'API, comme à la connexion.
 */
@Component({
  selector: 'app-parametres',
  imports: [Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="page">
      <div class="page-header">
        <div>
          <h1>Paramètres</h1>
          <p>Vos préférences d'envoi, l'apparence et votre mot de passe.</p>
        </div>
      </div>

      @switch (resultatMotDePasse()) {
        @case ('success') {
          <div class="alert alert-success" role="status"><app-icon name="check" /> Mot de passe enregistré. Vous pouvez vous connecter avec votre adresse e-mail et ce mot de passe.</div>
        }
        @case ('cancelled') {
          <div class="alert alert-info" role="status"><app-icon name="alert" /> Aucun changement : le mot de passe n'a pas été modifié.</div>
        }
        @case ('error') {
          <div class="alert alert-error" role="alert"><app-icon name="alert" /> Le mot de passe n'a pas pu être enregistré. Veuillez réessayer.</div>
        }
      }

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

      <section class="card reglage">
        <div class="texte">
          <h2 class="card-title"><app-icon name="settings" [size]="18" /> Apparence</h2>
          <p class="muted">
            Thème clair ou sombre, pour l'application et les pages de connexion. « Système » suit le réglage
            de votre appareil. Le choix est gardé dans ce navigateur.
          </p>
        </div>
        <div class="segments" role="radiogroup" aria-label="Thème">
          @for (o of themes; track o.valeur) {
            <label class="segment" [class.actif]="theme() === o.valeur">
              <input type="radio" name="theme" [value]="o.valeur" [checked]="theme() === o.valeur"
                (change)="choisirTheme(o.valeur)" />
              {{ o.libelle }}
            </label>
          }
        </div>
      </section>

      <section class="card reglage">
        <div class="texte">
          <h2 class="card-title"><app-icon name="lock" [size]="18" /> Mot de passe</h2>
          <p class="muted">
            Définissez un mot de passe pour vous connecter avec {{ utilisateur()?.email }}, par exemple si votre
            compte a été créé avec GitHub, ou changez celui que vous avez. La saisie se fait sur la page de
            connexion JobTrack sécurisée : l'application ne voit jamais votre mot de passe. Il pourra vous être
            demandé de vous reconnecter d'abord.
          </p>
        </div>
        <a class="btn" [href]="urlMotDePasse">Définir ou changer</a>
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
    .reglage + .reglage { margin-top: 16px; }
    .segments { flex: none; display: flex; padding: 3px; gap: 2px; border: 1px solid var(--jt-border); border-radius: 10px; background: var(--jt-surface-alt); }
    .segment { position: relative; padding: 7px 14px; border-radius: 7px; font-size: 13px; font-weight: 600; color: var(--jt-muted); cursor: pointer; }
    .segment input { position: absolute; opacity: 0; inset: 0; margin: 0; cursor: pointer; }
    .segment.actif { background: var(--jt-surface); color: var(--jt-ink); box-shadow: 0 1px 2px rgba(0, 0, 0, 0.12); }
    .segment:has(input:focus-visible) { outline: 2px solid var(--jt-accent); outline-offset: 1px; }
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
  private readonly router = inject(Router);
  private readonly themeService = inject(ThemeService);
  readonly theme = this.themeService.theme;
  readonly themes: { valeur: Theme; libelle: string }[] = [
    { valeur: 'systeme', libelle: 'Système' },
    { valeur: 'clair', libelle: 'Clair' },
    { valeur: 'sombre', libelle: 'Sombre' },
  ];

  choisirTheme(theme: Theme): void {
    this.themeService.choisir(theme);
  }

  /** Navigation complète : l'API redirige vers la page Keycloak « nouveau mot de passe ». */
  readonly urlMotDePasse = `${API}/auth/mot-de-passe`;
  /** Résultat renvoyé par Keycloak (?motDePasse=…), retiré ensuite de l'adresse. */
  readonly resultatMotDePasse = signal(inject(ActivatedRoute).snapshot.queryParamMap.get('motDePasse'));

  constructor() {
    if (this.resultatMotDePasse()) {
      this.router.navigate([], { queryParams: {}, replaceUrl: true });
    }
  }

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
