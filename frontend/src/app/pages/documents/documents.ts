import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { DocumentPdf, TypeDocument } from '../../core/models';
import { DocumentService } from '../../core/services/document.service';
import { Icon } from '../../shared/icon';

/** Écran 6 : CV et lettres (import PDF ≤ 5 Mo, versions nommées, téléchargement, suppression). */
@Component({
  selector: 'app-documents',
  imports: [DatePipe, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './documents.html',
  styleUrl: './documents.scss',
})
export class Documents {
  private readonly service = inject(DocumentService);

  readonly fichier = signal<File | null>(null);
  readonly nom = signal('');
  readonly type = signal<TypeDocument>('CV');
  readonly erreurFichier = signal<string | null>(null);
  readonly erreurNom = signal(false);
  readonly survol = signal(false);
  readonly info = signal<string | null>(null);

  readonly sections = computed(() => {
    const docs = this.service.documents().map((d) => ({ ...d, utilisations: this.service.nombreUtilisations(d.id) }));
    return [
      { titre: 'CV', docs: docs.filter((d) => d.type === 'CV') },
      { titre: 'Lettres de motivation', docs: docs.filter((d) => d.type === 'LETTRE') },
    ];
  });

  valeur(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  // --- Choix du fichier (clic ou glisser-déposer) ---

  choisir(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.prendre(input.files?.[0] ?? null);
    input.value = ''; // permet de re-sélectionner le même fichier
  }

  deposer(event: DragEvent): void {
    event.preventDefault();
    this.survol.set(false);
    this.prendre(event.dataTransfer?.files?.[0] ?? null);
  }

  survoler(event: DragEvent, actif: boolean): void {
    event.preventDefault();
    this.survol.set(actif);
  }

  private prendre(f: File | null): void {
    if (!f) return;
    const erreur = this.service.verifierFichier(f);
    this.erreurFichier.set(erreur);
    this.fichier.set(erreur ? null : f);
    if (!erreur && !this.nom()) {
      this.nom.set(f.name.replace(/\.pdf$/i, ''));
    }
  }

  importer(): void {
    const f = this.fichier();
    if (!f) {
      this.erreurFichier.set('Choisissez un fichier PDF.');
      return;
    }
    if (!this.nom().trim()) {
      this.erreurNom.set(true);
      return;
    }
    this.service.importer(f, this.nom().trim(), this.type()).subscribe({
      next: (d) => {
        this.info.set(`« ${d.nom} » a été importé.`);
        this.fichier.set(null);
        this.nom.set('');
        this.erreurNom.set(false);
      },
      error: (e: Error) => this.erreurFichier.set(e.message),
    });
  }

  telecharger(d: DocumentPdf): void {
    // Avec l'API : récupérer le blob puis créer un lien temporaire (voir DocumentService).
    this.info.set(`Téléchargement de « ${d.nom} » disponible une fois l'API branchée.`);
  }

  supprimer(d: DocumentPdf & { utilisations: number }): void {
    const avertissement = d.utilisations
      ? `\nIl est lié à ${d.utilisations} candidature(s) : le lien sera retiré.`
      : '';
    if (confirm(`Supprimer « ${d.nom} » ?${avertissement}`)) {
      this.service.supprimer(d.id).subscribe();
    }
  }

  taille(octets: number): string {
    return octets < 1024 * 1024
      ? `${Math.round(octets / 1024)} Ko`
      : `${(octets / 1024 / 1024).toFixed(1).replace('.', ',')} Mo`;
  }
}
