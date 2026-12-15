import { ChangeDetectionStrategy, Component, computed, DestroyRef, effect, inject, signal, untracked } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { PageReponse } from '../../core/api';
import { EtudiantResume } from '../../core/models';
import { AdminService } from '../../core/services/admin.service';
import { Icon } from '../../shared/icon';

const TAILLE = 10;

/** Super admin : liste paginée des étudiants avec recherche (GET /api/admin/etudiants). */
@Component({
  selector: 'app-admin-etudiants',
  imports: [RouterLink, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styleUrl: './admin.scss',
  template: `
    <div class="page">
      <div class="page-header">
        <div>
          <h1>Étudiants</h1>
          <p>{{ resultat()?.totalElements ?? '…' }} étudiant(s){{ recherche().trim() ? ' trouvé(s)' : ' inscrit(s)' }}</p>
        </div>
        <div class="search">
          <label for="a-search" class="sr-only">Rechercher un étudiant</label>
          <app-icon name="search" [size]="18" [stroke]="2" class="search-icon" />
          <input id="a-search" type="search" placeholder="Nom, prénom, e-mail…" [value]="recherche()"
            (input)="chercher($event)" />
        </div>
      </div>

      @if (erreur(); as e) {
        <div class="alert alert-error" role="alert"><app-icon name="alert" /> {{ e }}</div>
      }

      <div class="table-card">
        <div class="table-scroll">
          <table class="table">
            <thead>
              <tr>
                <th scope="col">Étudiant</th>
                <th scope="col" class="num">Candidatures</th>
                <th scope="col" class="w-10"><span class="sr-only">Ouvrir</span></th>
              </tr>
            </thead>
            <tbody>
              @for (e of resultat()?.contenu ?? []; track e.id) {
                <tr (click)="ouvrir(e.id)">
                  <th scope="row">
                    <div class="etudiant">
                      <a [routerLink]="['/admin/etudiants', e.id]" (click)="$event.stopPropagation()">{{ nomComplet(e) }}</a>
                      <span class="muted">{{ e.email }}</span>
                    </div>
                  </th>
                  <td class="num"><strong>{{ e.nbCandidatures }}</strong></td>
                  <td class="num"><app-icon name="chevron-right" [size]="18" class="chevron" /></td>
                </tr>
              } @empty {
                <tr><td colspan="3" class="empty-state">{{ resultat() ? 'Aucun étudiant trouvé.' : 'Chargement…' }}</td></tr>
              }
            </tbody>
          </table>
        </div>

        @if ((resultat()?.totalPages ?? 0) > 1) {
          <div class="pager">
            <span class="muted">Page {{ page() + 1 }} sur {{ resultat()!.totalPages }}</span>
            <nav aria-label="Pagination" class="pages">
              <button type="button" class="icon-btn" aria-label="Page précédente" [disabled]="page() === 0" (click)="page.set(page() - 1)">
                <app-icon name="chevron-left" [size]="18" />
              </button>
              @for (p of pages(); track p) {
                <button type="button" class="icon-btn" [class.current]="p === page()" [attr.aria-current]="p === page() ? 'page' : null"
                  (click)="page.set(p)">{{ p + 1 }}</button>
              }
              <button type="button" class="icon-btn" aria-label="Page suivante" [disabled]="page() + 1 >= resultat()!.totalPages"
                (click)="page.set(page() + 1)">
                <app-icon name="chevron-right" [size]="18" />
              </button>
            </nav>
          </div>
        }
      </div>
    </div>
  `,
})
export class AdminEtudiants {
  private readonly admin = inject(AdminService);
  private readonly router = inject(Router);

  readonly recherche = signal('');
  readonly page = signal(0);
  readonly resultat = signal<PageReponse<EtudiantResume> | null>(null);
  readonly erreur = signal<string | null>(null);
  readonly pages = computed(() => Array.from({ length: this.resultat()?.totalPages ?? 0 }, (_, i) => i));

  private minuteur?: ReturnType<typeof setTimeout>;
  /** Numéro de la dernière requête : une réponse plus ancienne arrivée en retard est ignorée. */
  private derniere = 0;

  constructor() {
    // Recharge à chaque changement de page ou de recherche
    effect(() => {
      const q = this.recherche();
      const page = this.page();
      untracked(() => this.charger(q, page));
    });
    inject(DestroyRef).onDestroy(() => clearTimeout(this.minuteur));
  }

  /** Recherche : attend 300 ms après la dernière frappe, puis repart de la première page. */
  chercher(evenement: Event): void {
    const valeur = (evenement.target as HTMLInputElement).value;
    clearTimeout(this.minuteur);
    this.minuteur = setTimeout(() => {
      this.page.set(0);
      this.recherche.set(valeur);
    }, 300);
  }

  ouvrir(id: number): void {
    this.router.navigate(['/admin/etudiants', id]);
  }

  nomComplet(e: EtudiantResume): string {
    return [e.prenom, e.nom].filter(Boolean).join(' ') || e.email;
  }

  private charger(q: string, page: number): void {
    const numero = ++this.derniere;
    this.erreur.set(null);
    this.admin.etudiants(q, page, TAILLE).subscribe({
      next: (r) => {
        if (numero === this.derniere) this.resultat.set(r);
      },
      error: (e: Error) => this.erreur.set(e.message),
    });
  }
}
