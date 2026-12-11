import { computed, Injectable, signal } from '@angular/core';
import { Observable, of, throwError } from 'rxjs';
import { DEMO_UTILISATEUR } from '../demo-data';
import { Role, Utilisateur } from '../models';

/**
 * Session de l'utilisateur.
 * Démo : aucune requête, l'utilisateur de démonstration est connecté.
 * Avec l'API : POST /api/auth/login et /api/auth/register renvoient un JWT ;
 * le stocker ici et l'ajouter aux requêtes via un intercepteur HTTP.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly _utilisateur = signal<Utilisateur | null>(null);

  readonly utilisateur = this._utilisateur.asReadonly();
  readonly connecte = computed(() => this._utilisateur() !== null);
  readonly initiales = computed(() => {
    const u = this._utilisateur();
    return u ? (u.prenom[0] + u.nom[0]).toUpperCase() : '';
  });

  connexion(email: string, motDePasse: string): Observable<Utilisateur> {
    if (!email || !motDePasse) {
      return throwError(() => new Error('Adresse e-mail ou mot de passe incorrect.'));
    }
    const u = { ...DEMO_UTILISATEUR, email };
    this._utilisateur.set(u);
    return of(u);
  }

  inscription(data: { prenom: string; nom: string; email: string; motDePasse: string }): Observable<Utilisateur> {
    const u: Utilisateur = { id: DEMO_UTILISATEUR.id, prenom: data.prenom, nom: data.nom, email: data.email, role: 'ETUDIANT' };
    this._utilisateur.set(u);
    return of(u);
  }

  deconnexion(): void {
    this._utilisateur.set(null);
  }

  /** Vrai si l'utilisateur a l'un des rôles donnés (aucun rôle donné = tout le monde). */
  aLeRole(roles?: Role[]): boolean {
    if (!roles || roles.length === 0) return true;
    const u = this._utilisateur();
    return !!u && roles.includes(u.role);
  }
}
