import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from './models';
import { AuthService } from './services/auth.service';

/** Redirige vers /connexion si personne n'est connecté. */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.connecte() ? true : inject(Router).createUrlTree(['/connexion']);
};

/**
 * Restreint une route à certains rôles, lus dans `data.roles` :
 *   { path: 'offres', canActivate: [roleGuard], data: { roles: ['RECRUTEUR'] }, ... }
 * Confort d'affichage uniquement : Spring doit vérifier le rôle sur chaque endpoint.
 */
export const roleGuard: CanActivateFn = (route) => {
  const roles = route.data['roles'] as Role[] | undefined;
  return inject(AuthService).aLeRole(roles) ? true : inject(Router).createUrlTree(['/tableau-de-bord']);
};
