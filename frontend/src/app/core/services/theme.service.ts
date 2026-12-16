import { Injectable, signal } from '@angular/core';

/** Choix d'apparence : suivre le système, ou forcer clair / sombre. */
export type Theme = 'systeme' | 'clair' | 'sombre';

/** Clé partagée avec index.html et les pages Keycloak (même origine), qui l'appliquent avant affichage. */
const CLE = 'jobtrack.theme';

/**
 * Thème clair / sombre. Le choix est gardé dans localStorage (par navigateur) et appliqué par
 * l'attribut data-theme de <html> (styles.scss) ; sans attribut, le thème du système s'applique.
 */
@Injectable({ providedIn: 'root' })
export class ThemeService {
  readonly theme = signal<Theme>(ThemeService.lire());

  choisir(theme: Theme): void {
    this.theme.set(theme);
    try {
      if (theme === 'systeme') {
        localStorage.removeItem(CLE);
      } else {
        localStorage.setItem(CLE, theme);
      }
    } catch {
      // Stockage indisponible (navigation privée stricte) : le choix vaut pour cette page seulement
    }
    ThemeService.appliquer(theme);
  }

  /** Même logique que le script de index.html. */
  static appliquer(theme: Theme): void {
    const html = document.documentElement;
    if (theme === 'systeme') {
      html.removeAttribute('data-theme');
    } else {
      html.setAttribute('data-theme', theme === 'sombre' ? 'dark' : 'light');
    }
  }

  private static lire(): Theme {
    try {
      const t = localStorage.getItem(CLE);
      return t === 'clair' || t === 'sombre' ? t : 'systeme';
    } catch {
      return 'systeme';
    }
  }
}
