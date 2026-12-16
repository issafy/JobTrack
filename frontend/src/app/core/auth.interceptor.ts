import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, from, switchMap, throwError } from 'rxjs';
import { API } from './api';
import { AuthService } from './services/auth.service';

/** Les endpoints de l'API sauf /api/auth/** (publics : pas de jeton, pas de nouvelle tentative). */
const estProtege = (req: HttpRequest<unknown>) => req.url.startsWith(`${API}/`) && !req.url.startsWith(`${API}/auth/`);

const avecJeton = (req: HttpRequest<unknown>, jeton: string | null) =>
  jeton ? req.clone({ setHeaders: { Authorization: `Bearer ${jeton}` } }) : req;

/**
 * Ajoute « Authorization: Bearer … » aux appels de l'API.
 * Sur un 401 (jeton expiré entre-temps), rafraîchit une fois et rejoue la requête.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!estProtege(req)) return next(req);
  const auth = inject(AuthService);

  return from(auth.jetonValide()).pipe(
    switchMap((jeton) =>
      next(avecJeton(req, jeton)).pipe(
        catchError((err: unknown) => {
          if (!(err instanceof HttpErrorResponse) || err.status !== 401 || !jeton) return throwError(() => err);
          return from(auth.rafraichir()).pipe(
            switchMap((nouveau) => (nouveau ? next(avecJeton(req, nouveau)) : throwError(() => err))),
          );
        }),
      ),
    ),
  );
};
