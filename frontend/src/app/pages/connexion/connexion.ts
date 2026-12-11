import { ChangeDetectionStrategy, Component, inject, input, linkedSignal, signal } from '@angular/core';
import { AbstractControl, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { Icon } from '../../shared/icon';
import { Logo } from '../../shared/logo';

type Mode = 'connexion' | 'inscription';

/** Écran 1 : connexion et inscription (onglets). /connexion?mode=inscription ouvre l'inscription. */
@Component({
  selector: 'app-connexion',
  imports: [ReactiveFormsModule, RouterLink, Icon, Logo],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './connexion.html',
  styleUrl: './connexion.scss',
})
export class Connexion {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** Paramètre d'URL ?mode=… (lié automatiquement par le routeur). */
  readonly modeParam = input<string | undefined>(undefined, { alias: 'mode' });
  readonly mode = linkedSignal<Mode>(() => (this.modeParam() === 'inscription' ? 'inscription' : 'connexion'));

  readonly erreur = signal<string | null>(null);
  readonly envoi = signal(false);

  readonly connexionForm = this.fb.group({
    email: ['', [Validators.required, Validators.email]],
    motDePasse: ['', Validators.required],
  });

  readonly inscriptionForm = this.fb.group({
    prenom: ['', Validators.required],
    nom: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    motDePasse: ['', [Validators.required, Validators.minLength(8)]],
  });

  readonly points = [
    'Statut et historique daté de chaque candidature',
    'Versions de CV et de lettres liées à chaque envoi',
    'Calendrier des entretiens et statistiques',
  ];

  changerMode(m: Mode): void {
    this.mode.set(m);
    this.erreur.set(null);
  }

  seConnecter(): void {
    if (this.connexionForm.invalid) {
      this.connexionForm.markAllAsTouched();
      return;
    }
    const { email, motDePasse } = this.connexionForm.getRawValue();
    this.soumettre(this.auth.connexion(email, motDePasse));
  }

  sInscrire(): void {
    if (this.inscriptionForm.invalid) {
      this.inscriptionForm.markAllAsTouched();
      return;
    }
    this.soumettre(this.auth.inscription(this.inscriptionForm.getRawValue()));
  }

  /** Vrai si le champ doit afficher son erreur (touché et invalide). */
  enErreur(form: 'connexion' | 'inscription', champ: string): boolean {
    const groupe: AbstractControl = form === 'connexion' ? this.connexionForm : this.inscriptionForm;
    const c = groupe.get(champ);
    return !!c && c.invalid && c.touched;
  }

  private soumettre(requete: ReturnType<AuthService['connexion']>): void {
    this.envoi.set(true);
    this.erreur.set(null);
    requete.subscribe({
      next: () => this.router.navigateByUrl('/tableau-de-bord'),
      error: (e: Error) => {
        this.erreur.set(e.message);
        this.envoi.set(false);
      },
    });
  }
}
