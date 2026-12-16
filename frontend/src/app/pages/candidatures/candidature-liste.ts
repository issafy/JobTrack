import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Statut, TypeCandidature } from '../../core/models';
import { estARelancer, joursSansNouvelles, LIBELLES_STATUT, LIBELLES_TYPE, STATUTS } from '../../core/regles';
import { CandidatureService } from '../../core/services/candidature.service';
import { DocumentService } from '../../core/services/document.service';
import { EntrepriseService } from '../../core/services/entreprise.service';
import { Icon } from '../../shared/icon';
import { StatusChip } from '../../shared/status-chip';

const PAR_PAGE = 8;

/**
 * Écran 3 : liste des candidatures, filtres, recherche, pagination, export CSV.
 * Démo : filtrage et pagination côté front. Avec l'API, envoyer les filtres et
 * ?page=&size= à GET /api/candidatures (Spring Page).
 */
@Component({
  selector: 'app-candidature-liste',
  imports: [RouterLink, DatePipe, Icon, StatusChip],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './candidature-liste.html',
  styleUrl: './candidature-liste.scss',
})
export class CandidatureListe {
  private readonly candidatureService = inject(CandidatureService);
  private readonly entrepriseService = inject(EntrepriseService);
  private readonly documentService = inject(DocumentService);

  readonly statuts = STATUTS;
  readonly libellesStatut = LIBELLES_STATUT;
  readonly libellesType = LIBELLES_TYPE;
  readonly entreprises = this.entrepriseService.entreprises;

  // Filtres
  readonly recherche = signal('');
  readonly filtreStatut = signal<Statut | ''>('');
  readonly filtreEntreprise = signal<number | ''>('');
  readonly filtreType = signal<TypeCandidature | ''>('');
  readonly page = signal(1);

  constructor() {
    // Revenir à la première page quand un filtre change
    effect(() => {
      this.recherche();
      this.filtreStatut();
      this.filtreEntreprise();
      this.filtreType();
      this.page.set(1);
    });
  }

  /** Lignes enrichies (nom d'entreprise, documents, relance), triées par date d'envoi décroissante. */
  private readonly lignes = computed(() => {
    const now = new Date();
    return this.candidatureService
      .candidatures()
      .map((c) => {
        const cv = this.documentService.parId(c.cvId);
        const entreprise = this.entrepriseService.parId(c.entrepriseId);
        return {
          ...c,
          entreprise: entreprise?.nom ?? '—',
          contactEmail: entreprise?.contactEmail || null,
          // « CV — v3 développeur web » → « CV v3 »
          documents: [cv ? cv.nom.match(/v\d+/)?.[0]?.replace(/^/, 'CV ') ?? 'CV' : null, c.lettreId ? 'Lettre' : null]
            .filter(Boolean)
            .join(' · ') || '—',
          aRelancer: estARelancer(c, now),
          jours: joursSansNouvelles(c, now),
        };
      })
      .sort((a, b) => b.dateEnvoi.localeCompare(a.dateEnvoi));
  });

  readonly filtrees = computed(() => {
    const q = this.recherche().trim().toLowerCase();
    const s = this.filtreStatut();
    const e = this.filtreEntreprise();
    const t = this.filtreType();
    return this.lignes().filter(
      (c) =>
        (!s || c.statut === s) &&
        (e === '' || c.entrepriseId === e) &&
        (!t || c.type === t) &&
        (!q || [c.poste, c.entreprise, c.notes, c.source].some((v) => v.toLowerCase().includes(q))),
    );
  });

  readonly nbPages = computed(() => Math.max(1, Math.ceil(this.filtrees().length / PAR_PAGE)));
  readonly pages = computed(() => Array.from({ length: this.nbPages() }, (_, i) => i + 1));
  readonly visibles = computed(() => this.filtrees().slice((this.page() - 1) * PAR_PAGE, this.page() * PAR_PAGE));
  readonly debut = computed(() => (this.filtrees().length ? (this.page() - 1) * PAR_PAGE + 1 : 0));
  readonly fin = computed(() => Math.min(this.page() * PAR_PAGE, this.filtrees().length));
  readonly nbRelances = computed(() => this.lignes().filter((c) => c.aRelancer).length);

  valeur(event: Event): string {
    return (event.target as HTMLInputElement | HTMLSelectElement).value;
  }

  choisirEntreprise(v: string): void {
    this.filtreEntreprise.set(v === '' ? '' : Number(v));
  }

  /** Candidature dont la relance est en cours d'envoi (bouton désactivé pendant ce temps). */
  readonly relanceEnCours = signal<number | null>(null);
  readonly message = signal<{ type: 'success' | 'error'; texte: string } | null>(null);

  /** Relance par e-mail au contact de l'entreprise, après confirmation. */
  relancer(c: { id: number; poste: string; entreprise: string; contactEmail: string | null }): void {
    if (!c.contactEmail || this.relanceEnCours() !== null) return;
    if (!confirm(`Envoyer une relance à ${c.contactEmail} (${c.entreprise}) pour « ${c.poste} » ?\nLe CV et la lettre liés seront joints à nouveau.`)) {
      return;
    }
    this.relanceEnCours.set(c.id);
    this.message.set(null);
    this.candidatureService.relancer(c.id).subscribe({
      next: () => {
        this.relanceEnCours.set(null);
        this.message.set({ type: 'success', texte: `Relance envoyée à ${c.contactEmail} pour « ${c.poste} ».` });
      },
      error: (e: Error) => {
        this.relanceEnCours.set(null);
        this.message.set({ type: 'error', texte: e.message });
      },
    });
  }

  supprimer(id: number, poste: string): void {
    if (confirm(`Supprimer la candidature « ${poste} » ?`)) {
      this.candidatureService.supprimer(id).subscribe();
    }
  }

  /** Bonus du cahier des charges : export CSV des candidatures filtrées. */
  exporterCsv(): void {
    const entete = ['Poste', 'Entreprise', 'Type', 'Date envoi', 'Statut', 'Source'];
    const echapper = (v: string) => `"${v.replace(/"/g, '""')}"`;
    const lignes = this.filtrees().map((c) =>
      [c.poste, c.entreprise, LIBELLES_TYPE[c.type], c.dateEnvoi, LIBELLES_STATUT[c.statut], c.source].map(echapper).join(';'),
    );
    // BOM UTF-8 + « ; » pour qu'Excel en français ouvre le fichier correctement
    const blob = new Blob(['﻿' + [entete.join(';'), ...lignes].join('\r\n')], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'candidatures.csv';
    a.click();
    URL.revokeObjectURL(url);
  }
}
