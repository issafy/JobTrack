import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { Role } from '../../core/models';
import { AuthService } from '../../core/services/auth.service';
import { CandidatureService } from '../../core/services/candidature.service';
import { Icon, IconName } from '../../shared/icon';
import { Logo } from '../../shared/logo';

interface NavItem {
  label: string;
  path: string;
  icon: IconName;
  /** Rôles autorisés ; absent = tout utilisateur connecté. */
  roles?: Role[];
}

/**
 * Menu latéral. Pour une page réservée à un rôle, ajouter `roles` à l'entrée
 * (et `roleGuard` + `data.roles` à la route correspondante).
 */
const NAV: NavItem[] = [
  { label: 'Tableau de bord', path: '/tableau-de-bord', icon: 'dashboard', roles: ['ETUDIANT'] },
  { label: 'Candidatures', path: '/candidatures', icon: 'send', roles: ['ETUDIANT'] },
  { label: 'Entreprises', path: '/entreprises', icon: 'building', roles: ['ETUDIANT'] },
  { label: 'CV et lettres', path: '/documents', icon: 'file', roles: ['ETUDIANT'] },
  { label: 'Calendrier', path: '/calendrier', icon: 'calendar', roles: ['ETUDIANT'] },
  { label: 'Paramètres', path: '/parametres', icon: 'settings', roles: ['ETUDIANT'] },
  { label: "Vue d'ensemble", path: '/admin', icon: 'chart', roles: ['SUPER_ADMIN'] },
  { label: 'Étudiants', path: '/admin/etudiants', icon: 'users', roles: ['SUPER_ADMIN'] },
];

@Component({
  selector: 'app-sidebar',
  imports: [RouterLink, RouterLinkActive, Icon, Logo],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.scss',
})
export class Sidebar {
  private readonly auth = inject(AuthService);
  private readonly candidatures = inject(CandidatureService).candidatures;

  readonly utilisateur = this.auth.utilisateur;
  readonly accueil = this.auth.accueil;
  readonly estAdmin = this.auth.estAdmin;
  readonly initiales = this.auth.initiales;
  readonly items = computed(() => NAV.filter((i) => this.auth.aLeRole(i.roles)));
  readonly nbCandidatures = computed(() => this.candidatures().length);

  deconnexion(): void {
    // Ferme aussi la session Keycloak, puis revient sur la page d'accueil
    this.auth.deconnexion();
  }
}
