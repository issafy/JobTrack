import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AbstractControl, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ModeEntretien, Statut, TypeCandidature } from '../../core/models';
import { aujourdhuiIso, estARelancer, joursSansNouvelles, LIBELLES_MODE, LIBELLES_STATUT, LIBELLES_TYPE, TRANSITIONS } from '../../core/regles';
import { AuthService } from '../../core/services/auth.service';
import { CandidatureService } from '../../core/services/candidature.service';
import { DocumentService } from '../../core/services/document.service';
import { EntrepriseService } from '../../core/services/entreprise.service';
import { EntretienService } from '../../core/services/entretien.service';
import { Icon } from '../../shared/icon';
import { StatusChip } from '../../shared/status-chip';

/**
 * Écran 4 : fiche d'une candidature (formulaire, statut, documents, entretiens, historique).
 * /candidatures/nouvelle → création ; /candidatures/:id → modification.
 */
@Component({
  selector: 'app-candidature-fiche',
  imports: [ReactiveFormsModule, RouterLink, DatePipe, Icon, StatusChip],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './candidature-fiche.html',
  styleUrl: './candidature-fiche.scss',
})
export class CandidatureFiche {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly router = inject(Router);
  private readonly candidatureService = inject(CandidatureService);
  private readonly entrepriseService = inject(EntrepriseService);
  private readonly documentService = inject(DocumentService);
  private readonly entretienService = inject(EntretienService);
  private readonly auth = inject(AuthService);

  /** Paramètre de route :id (absent pour /candidatures/nouvelle). */
  readonly id = input<string>();

  readonly libellesStatut = LIBELLES_STATUT;
  readonly libellesMode = LIBELLES_MODE;
  readonly modes = Object.keys(LIBELLES_MODE) as ModeEntretien[];

  readonly entreprises = this.entrepriseService.entreprises;
  readonly cvs = computed(() => this.documentService.documents().filter((d) => d.type === 'CV'));
  readonly lettres = computed(() => this.documentService.documents().filter((d) => d.type === 'LETTRE'));

  readonly candidature = computed(() => {
    const id = Number(this.id());
    return Number.isFinite(id) ? this.candidatureService.parId(id) : undefined;
  });
  readonly estNouvelle = computed(() => !this.id());
  /** « Introuvable » seulement une fois la liste chargée (sinon on verrait un flash pendant le chargement). */
  readonly introuvable = computed(() => !this.estNouvelle() && this.candidatureService.chargee() && !this.candidature());
  /** Change quand la candidature affichée est trouvée (ex. liste chargée après un rechargement de page). */
  private readonly candidatureId = computed(() => this.candidature()?.id);

  readonly entrepriseNom = computed(() => {
    const c = this.candidature();
    return c ? this.entrepriseService.parId(c.entrepriseId)?.nom ?? '' : '';
  });
  readonly typeLibelle = computed(() => {
    const c = this.candidature();
    return c ? LIBELLES_TYPE[c.type] : '';
  });

  /** Relance : sans nouvelle depuis 10 jours (envoi ou dernière relance) et adresse de l'entreprise. */
  readonly aRelancer = computed(() => {
    const c = this.candidature();
    return !!c && estARelancer(c, new Date());
  });
  readonly joursSansNouvelles = computed(() => {
    const c = this.candidature();
    return c ? joursSansNouvelles(c, new Date()) : 0;
  });
  readonly contactEmail = computed(() => {
    const c = this.candidature();
    return (c && this.entrepriseService.parId(c.entrepriseId)?.contactEmail) || null;
  });
  readonly relanceEnCours = signal(false);

  readonly transitions = computed<Statut[]>(() => {
    const c = this.candidature();
    return c ? TRANSITIONS[c.statut] : [];
  });

  readonly entretiens = computed(() => {
    const c = this.candidature();
    if (!c) return [];
    const maintenant = new Date();
    return this.entretienService.deCandidature(c.id).map((e) => ({
      ...e,
      date: new Date(e.dateHeure),
      passe: new Date(e.dateHeure) < maintenant,
    }));
  });

  readonly historique = computed(() => {
    const c = this.candidature();
    return c ? this.candidatureService.historiqueDe(c.id) : [];
  });

  readonly message = signal<{ type: 'success' | 'error'; texte: string } | null>(null);

  /** Case « Envoyer par e-mail » (création uniquement), pré-cochée selon la préférence de l'utilisateur. */
  readonly envoyerParEmail = signal(false);
  /** Entreprise choisie dans le formulaire, pour annoncer à qui l'e-mail partira. */
  private readonly entrepriseChoisieId = signal(0);
  readonly destinataire = computed(() => this.entrepriseService.parId(this.entrepriseChoisieId())?.contactEmail || null);
  readonly entrepriseChoisie = computed(() => this.entrepriseChoisieId() > 0);
  readonly ajoutEntretienOuvert = signal(false);

  readonly form = this.fb.group({
    poste: ['', Validators.required],
    entrepriseId: [0, Validators.min(1)],
    type: ['STAGE' as TypeCandidature],
    dateEnvoi: [aujourdhuiIso(), Validators.required],
    source: [''],
    notes: [''],
    cvId: [null as number | null],
    lettreId: [null as number | null],
  });

  readonly entretienForm = this.fb.group({
    date: ['', Validators.required],
    heure: ['', Validators.required],
    mode: ['VISIO' as ModeEntretien],
    lieuOuLien: ['', Validators.required],
    notes: [''],
  });

  constructor() {
    this.form.controls.entrepriseId.valueChanges.pipe(takeUntilDestroyed()).subscribe((v) => this.entrepriseChoisieId.set(Number(v) || 0));
    // Remplit le formulaire quand on change de candidature (et seulement à ce moment-là)
    effect(() => {
      const id = this.id();
      this.candidatureId();
      untracked(() => {
        const c = this.candidature();
        this.message.set(null);
        this.ajoutEntretienOuvert.set(false);
        if (c) {
          this.candidatureService.chargerDetail(c.id).subscribe({ error: () => undefined });
          this.form.reset({
            poste: c.poste,
            entrepriseId: c.entrepriseId,
            type: c.type,
            dateEnvoi: c.dateEnvoi,
            source: c.source,
            notes: c.notes,
            cvId: c.cvId,
            lettreId: c.lettreId,
          });
        } else if (!id) {
          this.form.reset();
          this.envoyerParEmail.set(this.auth.utilisateur()?.envoiAutomatique ?? false);
        }
      });
    });
  }

  /** Vrai si le champ doit afficher son erreur (touché et invalide). */
  enErreur(champ: string, form: AbstractControl = this.form): boolean {
    const c = form.get(champ);
    return !!c && c.invalid && c.touched;
  }

  enregistrer(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const data = this.form.getRawValue();
    const c = this.candidature();
    if (c) {
      this.candidatureService.modifier(c.id, data).subscribe({
        next: () => this.message.set({ type: 'success', texte: 'Candidature enregistrée.' }),
        error: (e: Error) => this.message.set({ type: 'error', texte: e.message }),
      });
    } else {
      this.candidatureService.creer(data, this.envoyerParEmail()).subscribe({
        next: (nouvelle) => this.router.navigate(['/candidatures', nouvelle.id]),
        error: (e: Error) => this.message.set({ type: 'error', texte: e.message }),
      });
    }
  }

  relancer(): void {
    const c = this.candidature();
    const contact = this.contactEmail();
    if (!c || !contact || this.relanceEnCours()) return;
    if (!confirm(`Envoyer une relance à ${contact} pour « ${c.poste} » ?\nLe CV et la lettre liés seront joints à nouveau.`)) return;
    this.relanceEnCours.set(true);
    this.candidatureService.relancer(c.id).subscribe({
      next: () => {
        this.relanceEnCours.set(false);
        this.message.set({ type: 'success', texte: `Relance envoyée à ${contact}.` });
      },
      error: (e: Error) => {
        this.relanceEnCours.set(false);
        this.message.set({ type: 'error', texte: e.message });
      },
    });
  }

  supprimer(): void {
    const c = this.candidature();
    if (c && confirm(`Supprimer la candidature « ${c.poste} » ?`)) {
      this.candidatureService.supprimer(c.id).subscribe(() => this.router.navigateByUrl('/candidatures'));
    }
  }

  changerStatut(statut: Statut): void {
    const c = this.candidature();
    if (!c) return;
    this.candidatureService.changerStatut(c.id, statut).subscribe({
      next: () => this.message.set({ type: 'success', texte: `Statut passé à « ${LIBELLES_STATUT[statut]} ».` }),
      error: (e: Error) => this.message.set({ type: 'error', texte: e.message }),
    });
  }

  ajouterEntretien(): void {
    const c = this.candidature();
    if (!c) return;
    if (this.entretienForm.invalid) {
      this.entretienForm.markAllAsTouched();
      return;
    }
    const v = this.entretienForm.getRawValue();
    this.entretienService
      .creer({ candidatureId: c.id, dateHeure: `${v.date}T${v.heure}`, mode: v.mode, lieuOuLien: v.lieuOuLien, notes: v.notes })
      .subscribe(() => {
        this.entretienForm.reset();
        this.ajoutEntretienOuvert.set(false);
      });
  }

  supprimerEntretien(id: number): void {
    if (confirm('Supprimer cet entretien ?')) {
      this.entretienService.supprimer(id).subscribe();
    }
  }

  libelleTransition(statut: Statut): string {
    return { ENVOYE: 'Marquer envoyée', ENTRETIEN: 'Passer en entretien', ACCEPTE: 'Marquer acceptée', REFUSE: 'Marquer refusée' }[statut];
  }
}
