import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from './models';
import { AuthService } from './services/auth.service';

/** Redirige vers /connexion si personne n'est connecté. */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.connecte() ? true : inject(Router).createUrlTree(['/connexion']);
};

/** Page de connexion : inutile si l'on est déjà connecté. */
export const inviteGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.connecte() ? inject(Router).createUrlTree([auth.accueil()]) : true;
};

/**
 * Restreint une route à certains rôles, lus dans `data.roles` :
 *   { path: 'admin', canActivate: [roleGuard], data: { roles: ['SUPER_ADMIN'] }, ... }
 * Mauvais rôle : renvoi vers l'accueil du rôle. Confort d'affichage : Spring vérifie chaque endpoint (403).
 */
export const roleGuard: CanActivateFn = (route) => {
  const roles = route.data['roles'] as Role[] | undefined;
  const auth = inject(AuthService);
  return auth.aLeRole(roles) ? true : inject(Router).createUrlTree([auth.accueil()]);
};
