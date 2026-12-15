import { DecimalPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { StatistiquesGlobales } from '../../core/models';
import { AdminService } from '../../core/services/admin.service';
import { AuthService } from '../../core/services/auth.service';
import { Icon } from '../../shared/icon';
import { Repartition } from './repartition';

/** Super admin : chiffres de toute la plateforme (GET /api/admin/statistiques). */
@Component({
  selector: 'app-admin-accueil',
  imports: [DecimalPipe, RouterLink, Icon, Repartition],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styleUrl: './admin.scss',
  template: `
    <div class="page">
      <div class="page-header">
        <div>
          <h1>Vue d'ensemble</h1>
          <p>Bonjour {{ utilisateur()?.prenom }} · toutes les données de la plateforme</p>
        </div>
        <a routerLink="/admin/etudiants" class="btn btn-primary">
          <app-icon name="users" [size]="18" [stroke]="2" /> Voir les étudiants
        </a>
      </div>

      @if (erreur(); as e) {
        <div class="alert alert-error" role="alert"><app-icon name="alert" /> {{ e }}</div>
      }

      @if (stats(); as s) {
        <div class="kpis">
          <div class="card kpi">
            <span class="kpi-label">Étudiants</span>
            <span class="kpi-value">{{ s.nbEtudiants }}</span>
            <span class="kpi-sub">comptes étudiants inscrits</span>
          </div>
          <div class="card kpi">
            <span class="kpi-label">Candidatures</span>
            <span class="kpi-value">{{ s.nbCandidatures }}</span>
            <span class="kpi-sub">tous étudiants confondus</span>
          </div>
          <div class="card kpi">
            <span class="kpi-label">Taux d'entretien</span>
            <span class="kpi-value">{{ s.tauxEntretien | number: '1.0-1' }} %</span>
            <span class="kpi-sub">candidatures avec au moins un entretien</span>
          </div>
          <div class="card kpi">
            <span class="kpi-label">Taux d'acceptation</span>
            <span class="kpi-value">{{ s.tauxAcceptation | number: '1.0-1' }} %</span>
            <span class="kpi-sub">{{ s.parStatut.ACCEPTE }} offre(s) acceptée(s)</span>
          </div>
        </div>

        <div class="duo">
          <section class="card stack">
            <h2 class="card-title">Candidatures par statut</h2>
            <app-repartition [parStatut]="s.parStatut" />
          </section>
          <section class="card stack">
            <h2 class="card-title">Volumes</h2>
            <ul class="volumes">
              <li><app-icon name="building" [size]="18" /> Entreprises suivies <strong>{{ s.nbEntreprises }}</strong></li>
              <li><app-icon name="calendar" [size]="18" /> Entretiens planifiés <strong>{{ s.nbEntretiens }}</strong></li>
              <li><app-icon name="file" [size]="18" /> CV et lettres importés <strong>{{ s.nbDocuments }}</strong></li>
            </ul>
          </section>
        </div>
      } @else if (!erreur()) {
        <p class="muted chargement">Chargement…</p>
      }
    </div>
  `,
})
export class AdminAccueil {
  readonly utilisateur = inject(AuthService).utilisateur;
  readonly stats = signal<StatistiquesGlobales | null>(null);
  readonly erreur = signal<string | null>(null);

  constructor() {
    inject(AdminService).statistiques().subscribe({
      next: (s) => this.stats.set(s),
      error: (e: Error) => this.erreur.set(e.message),
    });
  }
}
