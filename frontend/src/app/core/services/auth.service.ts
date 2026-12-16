import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { firstValueFrom, map, Observable, tap } from 'rxjs';
import { API, traduireErreur } from '../api';
import { Role, Utilisateur } from '../models';

/** Jetons Keycloak, tels que renvoyés par l'API (callback et POST /api/auth/refresh). */
export interface Jetons {
  accessToken: string;
  refreshToken: string;
  idToken: string;
  /** Instant d'expiration de l'accessToken, en millisecondes (Date.now()). */
  expireLe: number;
}

/** Profil renvoyé par GET /api/utilisateurs/moi. */
interface Profil {
  id: number;
  email: string;
  nom: string | null;
  prenom: string | null;
  role: Role;
  envoiAutomatique: boolean;
}

const CLE_STOCKAGE = 'jobtrack.jetons';
/** Rafraîchir un peu avant l'expiration réelle (horloges décalées, requêtes lentes). */
const MARGE_MS = 30_000;

/**
 * Session de l'utilisateur.
 *
 * Connexion et inscription se font sur les pages Keycloak, via l'API :
 *   1. connexion() / inscription() : navigation complète vers /api/auth/login ou /register ;
 *   2. Keycloak → API → /auth/callback#accessToken=…  (voir pages/auth-callback) ;
 *   3. terminerConnexion() garde les jetons et charge le profil (/api/utilisateurs/moi).
 * Les jetons sont gardés dans sessionStorage : ils survivent à un rechargement de page,
 * pas à la fermeture de l'onglet. L'intercepteur (auth.interceptor.ts) les ajoute aux requêtes.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);

  private readonly _utilisateur = signal<Utilisateur | null>(null);
  private jetons: Jetons | null = this.lireJetons();
  private rafraichissement: Promise<string | null> | null = null;

  readonly utilisateur = this._utilisateur.asReadonly();
  readonly connecte = computed(() => this._utilisateur() !== null);
  readonly estAdmin = computed(() => this._utilisateur()?.role === 'SUPER_ADMIN');
  /** Page d'accueil de la partie connectée, selon le rôle. */
  readonly accueil = computed(() => (this.estAdmin() ? '/admin' : '/tableau-de-bord'));
  readonly initiales = computed(() => {
    const u = this._utilisateur();
    return u ? ((u.prenom[0] ?? '') + (u.nom[0] ?? '')).toUpperCase() || u.email[0].toUpperCase() : '';
  });

  /** Ouvre la page de connexion Keycloak (quitte l'application). */
  connexion(): void {
    window.location.href = `${API}/auth/login`;
  }

  /** Ouvre la page d'inscription Keycloak (quitte l'application). */
  inscription(): void {
    window.location.href = `${API}/auth/register`;
  }

  /** Retour de Keycloak : fragment « accessToken=…&refreshToken=…&idToken=…&expiresIn=… ». */
  terminerConnexion(fragment: string): Observable<Utilisateur> {
    const p = new URLSearchParams(fragment);
    const accessToken = p.get('accessToken');
    const refreshToken = p.get('refreshToken');
    if (!accessToken || !refreshToken) {
      throw new Error('Réponse de connexion incomplète. Veuillez réessayer.');
    }
    this.enregistrer({
      accessToken,
      refreshToken,
      idToken: p.get('idToken') ?? '',
      expireLe: Date.now() + Number(p.get('expiresIn') ?? 0) * 1000,
    });
    return this.chargerProfil();
  }

  /**
   * Au démarrage de l'application : si des jetons sont gardés, recharge le profil.
   * Échec (jetons expirés, API arrêtée…) = simplement déconnecté.
   */
  async restaurer(): Promise<void> {
    if (!this.jetons) return;
    try {
      await firstValueFrom(this.chargerProfil());
    } catch {
      this.oublier();
    }
  }

  /** Ferme la session Keycloak puis revient sur la page d'accueil (quitte l'application). */
  deconnexion(): void {
    const idToken = this.jetons?.idToken ?? '';
    this.oublier();
    window.location.href = `${API}/auth/logout?idToken=` + encodeURIComponent(idToken);
  }

  /** Jeton à envoyer à l'API, rafraîchi s'il est sur le point d'expirer ; null si déconnecté. */
  async jetonValide(): Promise<string | null> {
    if (!this.jetons) return null;
    if (Date.now() < this.jetons.expireLe - MARGE_MS) return this.jetons.accessToken;
    return this.rafraichir();
  }

  /** Nouveaux jetons via POST /api/auth/refresh ; un seul appel à la fois. */
  rafraichir(): Promise<string | null> {
    const refreshToken = this.jetons?.refreshToken;
    if (!refreshToken) return Promise.resolve(null);
    this.rafraichissement ??= firstValueFrom(
      this.http.post<{ accessToken: string; refreshToken: string; idToken: string; expiresIn: number }>(
        `${API}/auth/refresh`,
        { refreshToken },
      ),
    )
      .then((r) => {
        this.enregistrer({
          accessToken: r.accessToken,
          refreshToken: r.refreshToken,
          idToken: r.idToken ?? this.jetons?.idToken ?? '',
          expireLe: Date.now() + r.expiresIn * 1000,
        });
        return r.accessToken;
      })
      .catch(() => {
        this.oublier();
        return null;
      })
      .finally(() => (this.rafraichissement = null));
    return this.rafraichissement;
  }

  /** PATCH /api/utilisateurs/moi/preferences : envoi automatique des nouvelles candidatures. */
  changerEnvoiAutomatique(envoiAutomatique: boolean): Observable<Utilisateur> {
    return this.http.patch<Profil>(`${API}/utilisateurs/moi/preferences`, { envoiAutomatique }).pipe(
      map((p): Utilisateur => ({ id: p.id, email: p.email, nom: p.nom ?? '', prenom: p.prenom ?? '', role: p.role, envoiAutomatique: p.envoiAutomatique })),
      tap((u) => this._utilisateur.set(u)),
      traduireErreur(),
    );
  }

  /** Vrai si l'utilisateur a l'un des rôles donnés (aucun rôle donné = tout le monde). */
  aLeRole(roles?: Role[]): boolean {
    if (!roles || roles.length === 0) return true;
    const u = this._utilisateur();
    return !!u && roles.includes(u.role);
  }

  private chargerProfil(): Observable<Utilisateur> {
    return this.http.get<Profil>(`${API}/utilisateurs/moi`).pipe(
      map((p): Utilisateur => ({ id: p.id, email: p.email, nom: p.nom ?? '', prenom: p.prenom ?? '', role: p.role, envoiAutomatique: p.envoiAutomatique })),
      tap({ next: (u) => this._utilisateur.set(u), error: () => this.oublier() }),
    );
  }

  private enregistrer(jetons: Jetons): void {
    this.jetons = jetons;
    sessionStorage.setItem(CLE_STOCKAGE, JSON.stringify(jetons));
  }

  /** Efface la session locale (sans passer par Keycloak). */
  private oublier(): void {
    this.jetons = null;
    this._utilisateur.set(null);
    sessionStorage.removeItem(CLE_STOCKAGE);
  }

  private lireJetons(): Jetons | null {
    try {
      const brut = sessionStorage.getItem(CLE_STOCKAGE);
      return brut ? (JSON.parse(brut) as Jetons) : null;
    } catch {
      return null;
    }
  }
}
