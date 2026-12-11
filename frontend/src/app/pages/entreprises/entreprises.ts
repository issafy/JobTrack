import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Entreprise } from '../../core/models';
import { EntrepriseService } from '../../core/services/entreprise.service';
import { Icon } from '../../shared/icon';

/** Écran 5 : entreprises (liste, recherche, ajout, modification, suppression). */
@Component({
  selector: 'app-entreprises',
  imports: [ReactiveFormsModule, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './entreprises.html',
  styleUrl: './entreprises.scss',
})
export class Entreprises {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly service = inject(EntrepriseService);

  readonly recherche = signal('');
  readonly enEdition = signal<Entreprise | null>(null);
  readonly erreur = signal<string | null>(null);
  readonly succes = signal<string | null>(null);

  readonly lignes = computed(() => {
    const q = this.recherche().trim().toLowerCase();
    return this.service
      .entreprises()
      .filter((e) => !q || [e.nom, e.secteur, e.ville, e.contactNom].some((v) => v.toLowerCase().includes(q)))
      .map((e) => ({ ...e, nbCandidatures: this.service.nombreCandidatures(e.id) }))
      .sort((a, b) => a.nom.localeCompare(b.nom, 'fr'));
  });

  readonly total = computed(() => this.service.entreprises().length);

  readonly form = this.fb.group({
    nom: ['', Validators.required],
    secteur: [''],
    ville: [''],
    siteWeb: [''],
    contactNom: [''],
    contactEmail: ['', Validators.email],
    contactTel: [''],
  });

  valeur(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  enErreur(champ: string): boolean {
    const c = this.form.get(champ);
    return !!c && c.invalid && c.touched;
  }

  modifier(e: Entreprise): void {
    this.enEdition.set(e);
    this.form.reset({
      nom: e.nom,
      secteur: e.secteur,
      ville: e.ville,
      siteWeb: e.siteWeb,
      contactNom: e.contactNom,
      contactEmail: e.contactEmail,
      contactTel: e.contactTel,
    });
  }

  annulerEdition(): void {
    this.enEdition.set(null);
    this.form.reset();
  }

  enregistrer(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const data = this.form.getRawValue();
    const edit = this.enEdition();
    const requete = edit ? this.service.modifier(edit.id, data) : this.service.creer(data);
    requete.subscribe({
      next: (e) => {
        this.succes.set(edit ? `${e.nom} a été modifiée.` : `${e.nom} a été ajoutée.`);
        this.erreur.set(null);
        this.annulerEdition();
      },
      error: (err: Error) => this.erreur.set(err.message),
    });
  }

  supprimer(e: Entreprise): void {
    if (!confirm(`Supprimer ${e.nom} ?`)) return;
    this.service.supprimer(e.id).subscribe({
      next: () => {
        this.succes.set(`${e.nom} a été supprimée.`);
        this.erreur.set(null);
        if (this.enEdition()?.id === e.id) this.annulerEdition();
      },
      error: (err: Error) => {
        this.erreur.set(err.message);
        this.succes.set(null);
      },
    });
  }
}
