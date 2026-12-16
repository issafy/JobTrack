import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { catchError, EMPTY, expand, MonoTypeOperatorFunction, Observable, reduce, throwError } from 'rxjs';

/**
 * Racine de l'API, lue au chargement dans config.js (window.JOBTRACK_API) :
 * - « /api » avec ng serve, qui la redirige vers Spring (proxy.conf.json) ;
 * - « http://localhost:8080/api » dans le conteneur Docker (variable API_URL), appel direct à Spring (CORS).
 */
export const API: string = (globalThis as { JOBTRACK_API?: string }).JOBTRACK_API ?? '/api';

/** Page renvoyée par les listes paginées de Spring (record PageReponse). */
export interface PageReponse<T> {
  contenu: T[];
  page: number;
  taille: number;
  totalElements: number;
  totalPages: number;
}

/** Charge TOUTES les pages d'une liste (100 éléments par requête) et renvoie un seul tableau. */
export function chargerToutes<T>(http: HttpClient, chemin: string, params: Record<string, string> = {}): Observable<T[]> {
  const page = (numero: number) =>
    http.get<PageReponse<T>>(`${API}/${chemin}`, { params: { ...params, page: numero, size: 100 } });
  return page(0).pipe(
    expand((p) => (p.page + 1 < p.totalPages ? page(p.page + 1) : EMPTY)),
    reduce((tous, p) => tous.concat(p.contenu), [] as T[]),
  );
}

/**
 * Transforme une erreur HTTP en Error avec un message français lisible,
 * à partir du JSON du backend : { status, message, details }.
 */
export function traduireErreur<T>(): MonoTypeOperatorFunction<T> {
  return catchError((erreur: unknown) => throwError(() => new Error(messageDe(erreur))));
}

function messageDe(erreur: unknown): string {
  if (erreur instanceof HttpErrorResponse) {
    if (erreur.status === 0) {
      return 'Le serveur ne répond pas. Vérifiez que le backend est démarré.';
    }
    const corps = erreur.error as { message?: string; details?: string[] } | null;
    if (corps && typeof corps.message === 'string') {
      const details = corps.details?.length ? ` ${corps.details.join(' ; ')}` : '';
      return corps.message + details;
    }
    if (erreur.status === 401) return 'Session expirée : reconnectez-vous.';
    if (erreur.status === 403) return 'Accès refusé.';
    return `Erreur du serveur (${erreur.status}).`;
  }
  return erreur instanceof Error ? erreur.message : 'Erreur inattendue.';
}
