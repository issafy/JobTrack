import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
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
  { label: 'Tableau de bord', path: '/tableau-de-bord', icon: 'dashboard' },
  { label: 'Candidatures', path: '/candidatures', icon: 'send' },
  { label: 'Entreprises', path: '/entreprises', icon: 'building' },
  { label: 'CV et lettres', path: '/documents', icon: 'file' },
  { label: 'Calendrier', path: '/calendrier', icon: 'calendar' },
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
  private readonly router = inject(Router);
  private readonly candidatures = inject(CandidatureService).candidatures;

  readonly utilisateur = this.auth.utilisateur;
  readonly initiales = this.auth.initiales;
  readonly items = computed(() => NAV.filter((i) => this.auth.aLeRole(i.roles)));
  readonly nbCandidatures = computed(() => this.candidatures().length);

  deconnexion(): void {
    this.auth.deconnexion();
    this.router.navigateByUrl('/');
  }
}
