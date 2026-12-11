import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ModeEntretien } from '../../core/models';
import { LIBELLES_MODE } from '../../core/regles';
import { CandidatureService } from '../../core/services/candidature.service';
import { EntrepriseService } from '../../core/services/entreprise.service';
import { EntretienService } from '../../core/services/entretien.service';
import { Icon } from '../../shared/icon';

interface Jour {
  date: Date;
  iso: string;
  dansLeMois: boolean;
  aujourdhui: boolean;
}

const JOURS_SEMAINE = ['Lun.', 'Mar.', 'Mer.', 'Jeu.', 'Ven.', 'Sam.', 'Dim.'];

function iso(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

/**
 * Écran 7 : calendrier mensuel des entretiens.
 * Grille faite main pour coller à la maquette ; le cahier des charges cite FullCalendar,
 * qui peut la remplacer (@fullcalendar/angular, locale 'fr', initialView 'dayGridMonth').
 */
@Component({
  selector: 'app-calendrier',
  imports: [RouterLink, DatePipe, ReactiveFormsModule, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './calendrier.html',
  styleUrl: './calendrier.scss',
})
export class Calendrier {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly entretienService = inject(EntretienService);
  private readonly candidatureService = inject(CandidatureService);
  private readonly entrepriseService = inject(EntrepriseService);

  readonly joursSemaine = JOURS_SEMAINE;
  readonly libellesMode = LIBELLES_MODE;
  readonly modes = Object.keys(LIBELLES_MODE) as ModeEntretien[];

  /** Premier jour du mois affiché. */
  readonly mois = signal(new Date(new Date().getFullYear(), new Date().getMonth(), 1));
  readonly selection = signal(iso(new Date()));
  readonly formulaireOuvert = signal(false);

  /** Candidatures encore ouvertes (on ne planifie pas d'entretien sur une candidature close). */
  readonly candidaturesOuvertes = computed(() =>
    this.candidatureService
      .candidatures()
      .filter((c) => c.statut === 'ENVOYE' || c.statut === 'ENTRETIEN')
      .map((c) => ({ id: c.id, libelle: `${c.poste} — ${this.entrepriseService.parId(c.entrepriseId)?.nom ?? ''}` })),
  );

  /** Entretiens enrichis, regroupés par jour (clé AAAA-MM-JJ). */
  private readonly parJour = computed(() => {
    const map = new Map<string, { id: number; candidatureId: number; heure: string; entreprise: string; poste: string; mode: ModeEntretien; lieuOuLien: string; notes: string }[]>();
    for (const e of this.entretienService.entretiens()) {
      const c = this.candidatureService.parId(e.candidatureId);
      const cle = e.dateHeure.slice(0, 10);
      const item = {
        id: e.id,
        candidatureId: e.candidatureId,
        heure: e.dateHeure.slice(11, 16),
        entreprise: c ? this.entrepriseService.parId(c.entrepriseId)?.nom ?? '' : '',
        poste: c?.poste ?? '',
        mode: e.mode,
        lieuOuLien: e.lieuOuLien,
        notes: e.notes,
      };
      map.set(cle, [...(map.get(cle) ?? []), item].sort((a, b) => a.heure.localeCompare(b.heure)));
    }
    return map;
  });

  /** 5 ou 6 semaines complètes, du lundi au dimanche. */
  readonly semaines = computed(() => {
    const premier = this.mois();
    const decalage = (premier.getDay() + 6) % 7; // lundi = 0
    const debut = new Date(premier.getFullYear(), premier.getMonth(), 1 - decalage);
    const nbJoursMois = new Date(premier.getFullYear(), premier.getMonth() + 1, 0).getDate();
    const nbCases = Math.ceil((decalage + nbJoursMois) / 7) * 7;
    const aujourdhui = iso(new Date());

    const jours: Jour[] = [];
    for (let i = 0; i < nbCases; i++) {
      const d = new Date(debut.getFullYear(), debut.getMonth(), debut.getDate() + i);
      jours.push({ date: d, iso: iso(d), dansLeMois: d.getMonth() === premier.getMonth(), aujourdhui: iso(d) === aujourdhui });
    }
    return jours;
  });

  readonly entretiensSelection = computed(() => this.parJour().get(this.selection()) ?? []);
  readonly dateSelection = computed(() => new Date(this.selection() + 'T00:00:00'));

  readonly form = this.fb.group({
    candidatureId: [0, Validators.min(1)],
    heure: ['', Validators.required],
    mode: ['VISIO' as ModeEntretien],
    lieuOuLien: ['', Validators.required],
    notes: [''],
  });

  entretiensDu(isoJour: string) {
    return this.parJour().get(isoJour) ?? [];
  }

  libelleJour(j: Jour): string {
    const n = this.entretiensDu(j.iso).length;
    const date = j.date.toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' });
    return n ? `${date}, ${n} entretien${n > 1 ? 's' : ''}` : date;
  }

  moisPrecedent(): void {
    const m = this.mois();
    this.mois.set(new Date(m.getFullYear(), m.getMonth() - 1, 1));
  }

  moisSuivant(): void {
    const m = this.mois();
    this.mois.set(new Date(m.getFullYear(), m.getMonth() + 1, 1));
  }

  aujourdhui(): void {
    const now = new Date();
    this.mois.set(new Date(now.getFullYear(), now.getMonth(), 1));
    this.selection.set(iso(now));
  }

  choisir(j: Jour): void {
    this.selection.set(j.iso);
    if (!j.dansLeMois) {
      this.mois.set(new Date(j.date.getFullYear(), j.date.getMonth(), 1));
    }
  }

  enErreur(champ: string): boolean {
    const c = this.form.get(champ);
    return !!c && c.invalid && c.touched;
  }

  planifier(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.entretienService
      .creer({
        candidatureId: v.candidatureId,
        dateHeure: `${this.selection()}T${v.heure}`,
        mode: v.mode,
        lieuOuLien: v.lieuOuLien,
        notes: v.notes,
      })
      .subscribe(() => {
        this.form.reset();
        this.formulaireOuvert.set(false);
      });
  }
}
