import { ChangeDetectionStrategy, Component, inject, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { Logo } from '../../shared/logo';

/**
 * Retour de Keycloak : l'API redirige ici avec les jetons dans le fragment
 * (/auth/callback#accessToken=…&refreshToken=…&idToken=…&expiresIn=…).
 */
@Component({
  selector: 'app-auth-callback',
  imports: [Logo],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="attente" role="status">
      <app-logo [size]="40" />
      <p class="muted">Connexion en cours…</p>
    </div>
  `,
  styles: `
    .attente {
      min-height: 100vh;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 16px;
    }
  `,
})
export class AuthCallback implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  ngOnInit(): void {
    const fragment = window.location.hash.slice(1);
    // Retire tout de suite les jetons de la barre d'adresse et de l'historique.
    history.replaceState(null, '', window.location.pathname);

    try {
      this.auth.terminerConnexion(fragment).subscribe({
        next: () => this.router.navigateByUrl(this.auth.accueil(), { replaceUrl: true }),
        error: () => this.echec('Connexion impossible : session refusée ou serveur indisponible. Veuillez réessayer.'),
      });
    } catch (e) {
      this.echec((e as Error).message);
    }
  }

  private echec(message: string): void {
    this.router.navigate(['/connexion'], { queryParams: { erreur: message }, replaceUrl: true });
  }
}
