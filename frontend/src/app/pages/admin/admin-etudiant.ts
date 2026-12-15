import { DecimalPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { RouterLink } from '@angular/router';
import { EtudiantDetail } from '../../core/models';
import { AdminService } from '../../core/services/admin.service';
import { Icon } from '../../shared/icon';
import { Repartition } from './repartition';

const MOIS = ['janv.', 'févr.', 'mars', 'avr.', 'mai', 'juin', 'juil.', 'août', 'sept.', 'oct.', 'nov.', 'déc.'];

/** Super admin : fiche d'un étudiant (GET /api/admin/etudiants/{id}), en lecture seule. */
@Component({
  selector: 'app-admin-etudiant',
  imports: [DecimalPipe, RouterLink, Icon, Repartition],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styleUrl: './admin.scss',
  template: `
    <div class="page">
      <a routerLink="/admin/etudiants" class="back"><app-icon name="chevron-left" [size]="16" /> Retour aux étudiants</a>

      @if (erreur(); as e) {
        <div class="alert alert-error" role="alert"><app-icon name="alert" /> {{ e }}</div>
      }

      @if (etudiant(); as et) {
        <div class="page-header">
          <div>
            <h1>{{ nomComplet() }}</h1>
            <p>{{ et.email }}</p>
          </div>
        </div>

        <div class="kpis">
          <div class="card kpi">
            <span class="kpi-label">Candidatures</span>
            <span class="kpi-value">{{ et.statistiques.total }}</span>
            <span class="kpi-sub">{{ et.nbEntreprises }} entreprise(s) suivie(s)</span>
          </div>
          <div class="card kpi">
            <span class="kpi-label">Taux d'entretien</span>
            <span class="kpi-value">{{ et.statistiques.tauxEntretien | number: '1.0-1' }} %</span>
            <span class="kpi-sub">candidatures avec au moins un entretien</span>
          </div>
          <div class="card kpi">
            <span class="kpi-label">Taux d'acceptation</span>
            <span class="kpi-value">{{ et.statistiques.tauxAcceptation | number: '1.0-1' }} %</span>
            <span class="kpi-sub">{{ et.statistiques.parStatut.ACCEPTE }} offre(s) acceptée(s)</span>
          </div>
          <div class="card kpi">
            <span class="kpi-label">CV et lettres</span>
            <span class="kpi-value">{{ et.nbDocuments }}</span>
            <span class="kpi-sub">document(s) importé(s)</span>
          </div>
        </div>

        <div class="duo">
          <section class="card stack">
            <h2 class="card-title">Candidatures par statut</h2>
            <app-repartition [parStatut]="et.statistiques.parStatut" />
          </section>
          <section class="card stack">
            <h2 class="card-title">Envois par mois</h2>
            @if (mois().length) {
              <ul class="mois">
                @for (m of mois(); track m.cle) {
                  <li>
                    <span>{{ m.libelle }}</span>
                    <span class="barre" [style.width.%]="m.largeur"></span>
                    <strong>{{ m.nombre }}</strong>
                  </li>
                }
              </ul>
            } @else {
              <p class="muted">Aucun envoi pour le moment.</p>
            }
          </section>
        </div>
      } @else if (!erreur()) {
        <p class="muted chargement">Chargement…</p>
      }
    </div>
  `,
})
export class AdminEtudiant {
  private readonly admin = inject(AdminService);

  /** Paramètre de route :id (lié automatiquement par le routeur). */
  readonly id = input.required<string>();

  readonly etudiant = signal<EtudiantDetail | null>(null);
  readonly erreur = signal<string | null>(null);

  readonly nomComplet = computed(() => {
    const e = this.etudiant();
    return e ? [e.prenom, e.nom].filter(Boolean).join(' ') || e.email : '';
  });

  /** « 2026-10 » → « oct. 2026 », largeur relative au mois le plus chargé. */
  readonly mois = computed(() => {
    const liste = this.etudiant()?.statistiques.envoisParMois ?? [];
    const max = Math.max(1, ...liste.map((m) => m.nombre));
    return liste.map((m) => {
      const [annee, mois] = m.mois.split('-').map(Number);
      return { cle: m.mois, libelle: `${MOIS[mois - 1]} ${annee}`, nombre: m.nombre, largeur: (m.nombre / max) * 100 };
    });
  });

  constructor() {
    effect(() => {
      const id = Number(this.id());
      untracked(() => {
        this.etudiant.set(null);
        this.erreur.set(null);
        this.admin.etudiant(id).subscribe({
          next: (e) => this.etudiant.set(e),
          error: (e: Error) => this.erreur.set(e.message),
        });
      });
    });
  }
}
