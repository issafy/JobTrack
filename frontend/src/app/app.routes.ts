import { Routes } from '@angular/router';
import { authGuard, inviteGuard } from './core/guards';
import { Shell } from './layout/shell/shell';

/**
 * Pages publiques : accueil et connexion.
 * Pages connectées : dans le Shell (menu latéral), protégées par authGuard.
 * Pour réserver une page à un rôle : canActivate: [roleGuard], data: { roles: ['RECRUTEUR'] }
 */
export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'JobTrack — Suivez vos candidatures',
    loadComponent: () => import('./pages/accueil/accueil').then((m) => m.Accueil),
  },
  {
    path: 'connexion',
    title: 'Connexion — JobTrack',
    canActivate: [inviteGuard],
    loadComponent: () => import('./pages/connexion/connexion').then((m) => m.Connexion),
  },
  {
    // Retour de Keycloak (via /api/auth/callback) avec les jetons
    path: 'auth/callback',
    title: 'Connexion — JobTrack',
    loadComponent: () => import('./pages/auth-callback/auth-callback').then((m) => m.AuthCallback),
  },
  {
    path: '',
    component: Shell,
    canActivate: [authGuard],
    children: [
      {
        path: 'tableau-de-bord',
        title: 'Tableau de bord — JobTrack',
        loadComponent: () => import('./pages/tableau-de-bord/tableau-de-bord').then((m) => m.TableauDeBord),
      },
      {
        path: 'candidatures',
        title: 'Candidatures — JobTrack',
        loadComponent: () => import('./pages/candidatures/candidature-liste').then((m) => m.CandidatureListe),
      },
      {
        path: 'candidatures/nouvelle',
        title: 'Nouvelle candidature — JobTrack',
        loadComponent: () => import('./pages/candidatures/candidature-fiche').then((m) => m.CandidatureFiche),
      },
      {
        path: 'candidatures/:id',
        title: 'Candidature — JobTrack',
        loadComponent: () => import('./pages/candidatures/candidature-fiche').then((m) => m.CandidatureFiche),
      },
      {
        path: 'entreprises',
        title: 'Entreprises — JobTrack',
        loadComponent: () => import('./pages/entreprises/entreprises').then((m) => m.Entreprises),
      },
      {
        path: 'documents',
        title: 'CV et lettres — JobTrack',
        loadComponent: () => import('./pages/documents/documents').then((m) => m.Documents),
      },
      {
        path: 'calendrier',
        title: 'Calendrier — JobTrack',
        loadComponent: () => import('./pages/calendrier/calendrier').then((m) => m.Calendrier),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
