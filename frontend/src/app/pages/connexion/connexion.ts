import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { Icon } from '../../shared/icon';
import { Logo } from '../../shared/logo';

/**
 * Écran 1 : point d'entrée de la connexion et de l'inscription.
 * Les formulaires sont sur les pages Keycloak (thème JobTrack) ; on y arrive par l'API.
 * Keycloak revient ici avec ?erreur=… en cas d'échec ou d'annulation.
 * /connexion?mode=inscription met en avant la création de compte.
 */
@Component({
  selector: 'app-connexion',
  imports: [RouterLink, Icon, Logo],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './connexion.html',
  styleUrl: './connexion.scss',
})
export class Connexion {
  private readonly auth = inject(AuthService);

  /** Paramètres d'URL (liés automatiquement par le routeur). */
  readonly mode = input<string | undefined>(undefined);
  readonly erreur = input<string | undefined>(undefined);

  readonly points = [
    'Statut et historique daté de chaque candidature',
    'Versions de CV et de lettres liées à chaque envoi',
    'Calendrier des entretiens et statistiques',
  ];

  seConnecter(): void {
    this.auth.connexion();
  }

  sInscrire(): void {
    this.auth.inscription();
  }
}
