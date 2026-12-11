import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Sidebar } from '../sidebar/sidebar';

/** Mise en page des écrans connectés : menu latéral + contenu. Sur téléphone, le menu passe au-dessus. */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, Sidebar],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <app-sidebar class="side" />
    <main class="content"><router-outlet /></main>
  `,
  styles: `
    :host {
      min-height: 100vh;
      display: flex;
      flex-wrap: wrap;
    }
    .side {
      flex: 1 1 240px;
      max-width: 100%;
    }
    .content {
      flex: 999 1 560px;
      min-width: 0;
      padding: 40px 48px 56px;
    }
    @media (min-width: 900px) {
      .side {
        position: sticky;
        top: 0;
        height: 100vh;
        max-width: 264px;
      }
    }
    @media (max-width: 640px) {
      .content { padding: 24px 16px 40px; }
    }
  `,
})
export class Shell {}
